pipeline {
    agent any

    tools {
        jdk 'JDK17'
        maven 'Maven3'
        nodejs 'NodeJS20'
    }

    options {
        timeout(time: 30, unit: 'MINUTES')
        buildDiscarder(logRotator(numToKeepStr: '10'))
        disableConcurrentBuilds()
    }

    environment {
        PROJECT_NAME = 'ish-benefits-platform'
        DOCKER_REGISTRY = 'registry.ish-benefits.internal'
    }

    stages {
        stage('Checkout & Lint') {
            steps {
                echo 'Checking out source repository...'
                checkout scm
                sh 'git status'
            }
        }

        stage('Build Shared Common Libraries') {
            steps {
                dir('ish-backend') {
                    echo 'Compiling and installing ISH shared common libraries...'
                    sh 'mvn clean install -pl ish-common/ish-common-dto,ish-common/ish-common-security,ish-common/ish-common-events -DskipTests'
                }
            }
        }

        stage('Backend Unit & Integration Tests') {
            steps {
                dir('ish-backend') {
                    echo 'Running JUnit 5, AssertJ, and Mockito test suites...'
                    sh 'mvn test'
                }
            }
            post {
                always {
                    junit 'ish-backend/**/target/surefire-reports/*.xml'
                }
            }
        }

        stage('Frontend Build & Verification') {
            steps {
                dir('ish-frontend') {
                    echo 'Installing npm dependencies and building Angular artifacts...'
                    sh 'npm ci'
                    sh 'npm run build -- --configuration production'
                }
            }
        }

        stage('Docker Image Build') {
            when {
                branch 'main'
            }
            steps {
                echo 'Building production container images...'
                sh 'docker build -f docker/Dockerfile.backend --build-arg SERVICE_NAME=auth-user-service -t ${DOCKER_REGISTRY}/auth-user-service:${BUILD_NUMBER} .'
            }
        }
    }

    post {
        success {
            echo "CI Pipeline Succeeded for Build #${BUILD_NUMBER}!"
        }
        failure {
            echo "CI Pipeline Failed for Build #${BUILD_NUMBER}. Please check test logs."
        }
        always {
            cleanWs()
        }
    }
}
