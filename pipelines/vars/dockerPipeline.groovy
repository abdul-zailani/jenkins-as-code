def call(Map config = [:]) {
    def appName = config.appName ?: env.JOB_BASE_NAME
    def registry = config.registry ?: ''
    def dockerfile = config.dockerfile ?: 'Dockerfile'

    pipeline {
        agent any

        options {
            timestamps()
            ansiColor('xterm')
            buildDiscarder(logRotator(numToKeepStr: '10'))
            timeout(time: 10, unit: 'MINUTES')
        }

        environment {
            IMAGE_TAG = "${registry}/${appName}:${env.GIT_COMMIT.take(8)}"
            IMAGE_LATEST = "${registry}/${appName}:latest"
        }

        stages {
            stage('Build') {
                steps {
                    sh "docker build -f ${dockerfile} -t ${env.IMAGE_TAG} -t ${env.IMAGE_LATEST} ."
                }
            }

            stage('Push') {
                when { branch 'main' }
                steps {
                    sh "docker push ${env.IMAGE_TAG}"
                    sh "docker push ${env.IMAGE_LATEST}"
                }
            }
        }
    }
}
