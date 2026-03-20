# jenkins-as-code

Production-grade Jenkins setup managed entirely through code. No manual configuration — everything is version-controlled, reproducible, and environment-aware.

![Jenkins](https://img.shields.io/badge/Jenkins-2.462.3_LTS-D24939?style=flat&logo=jenkins&logoColor=white)
![JCasC](https://img.shields.io/badge/Config-as--Code-326CE5?style=flat)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?style=flat&logo=docker&logoColor=white)
![License](https://img.shields.io/github/license/abdul-zailani/jenkins-as-code)

## Why

Clicking through Jenkins UI to configure jobs, credentials, and security is:
- Not reproducible
- Not auditable
- Not recoverable after a crash

This project solves that. Everything lives in YAML and Groovy — `git clone`, `make up`, done.

## Architecture

```
┌─────────────────────────────────────────────────┐
│                 docker-compose                   │
│                                                  │
│  ┌────────────┐    ┌──────────────────────────┐ │
│  │  Jenkins    │◄───│  casc/{dev,prod}/         │ │
│  │  Controller │    │    jenkins.yaml           │ │
│  │             │    │    credentials.yaml       │ │
│  └──────┬─────┘    └──────────────────────────┘ │
│         │                                        │
│         ▼                                        │
│  ┌──────────────┐  ┌──────────────────────────┐ │
│  │  Shared       │  │  Prometheus metrics       │ │
│  │  Pipelines    │  │  :8080/prometheus          │ │
│  │  (vars/*.groovy) └──────────────────────────┘ │
│  └──────────────┘                                │
└─────────────────────────────────────────────────┘
```

## Quick Start

```bash
git clone https://github.com/abdul-zailani/jenkins-as-code.git
cd jenkins-as-code

cp .env.example .env
# Edit .env with your values

make up          # Start Jenkins (dev environment)
make up ENV=prod # Start with production config
```

Open http://localhost:8080 — login with `admin` / your `JENKINS_ADMIN_PASSWORD`.

## Project Structure

```
jenkins-as-code/
├── casc/
│   ├── dev/
│   │   ├── jenkins.yaml        # Dev: 2 executors, NORMAL mode
│   │   └── credentials.yaml    # Credentials via env vars
│   └── prod/
│       ├── jenkins.yaml        # Prod: 0 executors on controller
│       └── credentials.yaml    # + Vault/Secrets Manager ready
├── docker/
│   ├── Dockerfile              # Jenkins LTS + JDK17 + plugins
│   └── plugins.txt             # Pinned plugin versions
├── pipelines/
│   └── vars/
│       ├── goPipeline.groovy   # Go: lint → test → build → docker → deploy
│       └── dockerPipeline.groovy # Docker: build → push
├── examples/
│   ├── Jenkinsfile.go          # Usage example: Go service
│   └── Jenkinsfile.docker      # Usage example: Docker build
├── docker-compose.yml
├── Makefile
└── .env.example
```

## Environment Differences

| Setting | Dev | Prod |
|---------|-----|------|
| Executors on controller | 2 | 0 (agents only) |
| Mode | NORMAL | EXCLUSIVE |
| CRUMB client IP check | Disabled | Enabled |
| Default role | readonly | developer (build + cancel) |
| URL | localhost:8080 | jenkins.example.com |

## Shared Pipeline Libraries

Reusable pipelines that your projects consume via `@Library`:

### Go Pipeline

Full CI/CD for Go microservices:

```
Lint (golangci-lint) → Test (race + coverage) → Build → Docker → Deploy (kubectl)
```

```groovy
// In your Go project's Jenkinsfile:
@Library('jenkins-shared-library') _

goPipeline(
    appName: 'my-service',
    goVersion: '1.22',
    registry: '123456789.dkr.ecr.ap-southeast-1.amazonaws.com',
    deployEnv: 'dev'
)
```

### Docker Pipeline

Build and push container images:

```groovy
@Library('jenkins-shared-library') _

dockerPipeline(
    appName: 'my-app',
    registry: '123456789.dkr.ecr.ap-southeast-1.amazonaws.com'
)
```

## Credentials Management

**No secrets in code.** Credentials are injected via environment variables:

```bash
# .env (gitignored)
JENKINS_ADMIN_PASSWORD=your-secure-password
GITHUB_TOKEN=ghp_xxxxxxxxxxxx
SLACK_WEBHOOK_URL=https://hooks.slack.com/services/xxx
```

For production, use:
- AWS Secrets Manager via `kubernetes-credentials-provider` plugin
- HashiCorp Vault via `hashicorp-vault-plugin`

## Monitoring

Prometheus metrics are exposed at `/prometheus`. Scrape config:

```yaml
# prometheus.yml
scrape_configs:
  - job_name: jenkins
    metrics_path: /prometheus
    static_configs:
      - targets: ['jenkins:8080']
```

Key metrics: `jenkins_job_count_value`, `jenkins_queue_size_value`, `jenkins_node_count_value`, `jenkins_executor_count_value`.

## Commands

```bash
make up              # Start (dev)
make up ENV=prod     # Start (prod)
make down            # Stop
make restart         # Restart
make logs            # Tail logs
make clean           # Stop + remove volumes
make validate        # Validate CasC YAML syntax
```

## Extending

**Add a new pipeline:** Create `pipelines/vars/myPipeline.groovy`, use it with `myPipeline(...)` in Jenkinsfiles.

**Add credentials:** Add to `casc/{env}/credentials.yaml` using `${ENV_VAR}` interpolation.

**Add plugins:** Append to `docker/plugins.txt` with pinned version, rebuild with `make clean && make up`.

## License

[MIT](LICENSE)
