// Example: Go microservice pipeline
// Place this as 'Jenkinsfile' in your Go project root

@Library('jenkins-shared-library') _

goPipeline(
    appName: 'my-service',
    goVersion: '1.22',
    registry: '123456789.dkr.ecr.ap-southeast-1.amazonaws.com',
    deployEnv: 'dev'
)
