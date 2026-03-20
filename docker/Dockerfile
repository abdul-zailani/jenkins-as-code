FROM jenkins/jenkins:2.492.1-lts-jdk17

ENV JAVA_OPTS="-Djenkins.install.runSetupWizard=false -Djava.awt.headless=true"
ENV CASC_JENKINS_CONFIG="/var/jenkins_home/casc"

RUN jenkins-plugin-cli --plugins \
  configuration-as-code \
  job-dsl \
  workflow-aggregator \
  git \
  credentials-binding \
  pipeline-stage-view \
  blueocean \
  role-strategy \
  prometheus \
  docker-workflow \
  kubernetes \
  kubernetes-credentials-provider \
  aws-credentials \
  pipeline-utility-steps \
  generic-webhook-trigger \
  slack \
  timestamper \
  ansicolor \
  ws-cleanup

HEALTHCHECK --interval=30s --timeout=10s --retries=3 \
  CMD curl -sf http://localhost:8080/login || exit 1
