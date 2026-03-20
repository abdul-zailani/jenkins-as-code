def call(Map config = [:]) {
    def appName = config.appName ?: env.JOB_BASE_NAME
    def goVersion = config.goVersion ?: '1.22'
    def registry = config.registry ?: ''
    def deployEnv = config.deployEnv ?: 'dev'

    pipeline {
        agent any

        options {
            timestamps()
            ansiColor('xterm')
            buildDiscarder(logRotator(numToKeepStr: '10'))
            timeout(time: 15, unit: 'MINUTES')
        }

        environment {
            APP_NAME = "${appName}"
            GO_VERSION = "${goVersion}"
            CGO_ENABLED = '0'
        }

        stages {
            stage('Lint') {
                steps {
                    sh 'golangci-lint run ./...'
                }
            }

            stage('Test') {
                steps {
                    sh 'go test -race -coverprofile=coverage.out ./...'
                    sh 'go tool cover -func=coverage.out'
                }
                post {
                    always {
                        archiveArtifacts artifacts: 'coverage.out', allowEmptyArchive: true
                    }
                }
            }

            stage('Build') {
                steps {
                    sh "go build -ldflags='-s -w' -o bin/${appName} ./cmd/${appName}"
                }
            }

            stage('Docker') {
                when { branch 'main' }
                steps {
                    script {
                        def tag = "${registry}/${appName}:${env.GIT_COMMIT.take(8)}"
                        sh "docker build -t ${tag} ."
                        sh "docker push ${tag}"
                    }
                }
            }

            stage('Deploy') {
                when { branch 'main' }
                steps {
                    sh "kubectl set image deployment/${appName} ${appName}=${registry}/${appName}:${env.GIT_COMMIT.take(8)} -n ${deployEnv}"
                }
            }
        }

        post {
            failure {
                script {
                    if (env.SLACK_WEBHOOK_URL) {
                        slackSend(
                            channel: '#ci-alerts',
                            color: 'danger',
                            message: "❌ ${appName} build failed: ${env.BUILD_URL}"
                        )
                    }
                }
            }
        }
    }
}
