pipeline {
    agent any

    tools {
        maven 'Maven-3.9.16'
    }

    parameters {
        choice(
            name: 'APP_ENV',
            choices: ['dev', 'test'],
            description: 'Select application environment'
        )
    }

    stages {

        stage('Check Structure') {
            steps {
                bat 'if not exist pom.xml exit /b 1'
                bat 'echo pom.xml FOUND'

                bat 'if not exist Jenkinsfile exit /b 1'
                bat 'echo Jenkinsfile FOUND'

                bat 'if not exist src exit /b 1'
                bat 'echo src FOUND'
            }
        }

        stage('Build') {
            steps {
                bat 'mvn compile'
            }
        }

        stage('Static Analysis') {
            steps {
                bat 'mvn checkstyle:check'
            }
        }

        stage('Test') {
            steps {
                bat 'mvn test'
            }
        }

        stage('Package') {
            steps {
                bat 'mvn package -DskipTests'
            }
        }

        stage('Check Configuration') {
            steps {
                script {
                    if (!(params.APP_ENV in ['dev', 'test'])) {
                        error('Unsupported environment')
                    }

                    echo "Selected environment: ${params.APP_ENV}"

                    bat 'mvn dependency:copy-dependencies -DincludeScope=runtime'

                    bat """java "-Dapp.config=config/${params.APP_ENV}.properties" -cp "target/online-store-1.0-SNAPSHOT.jar;target/dependency/*" shop.Main --check-config"""
                }
            }
        }

        stage('Check Administrative Operation') {
            steps {
                withCredentials([
                    string(
                        credentialsId: 'shop-admin-token',
                        variable: 'SHOP_ADMIN_TOKEN'
                    )
                ]) {
                    script {
                        bat """@echo off
        java "-Dapp.config=config/${params.APP_ENV}.properties" -cp "target/online-store-1.0-SNAPSHOT.jar;target/dependency/*" shop.Main --check-admin
        """
                    }
                }
            }
        }
    }
}