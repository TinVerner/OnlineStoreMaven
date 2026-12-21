pipeline {
    agent any

    options {
        disableConcurrentBuilds()
    }

    tools {
        maven 'Maven-3.9.16'
    }

    environment {
        DEPLOY_DIR = 'D:\\University\\4_course\\7_semestr\\ИП ПРПО\\deploy\\OnlineStore'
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
                bat 'mvn test "-Dtest=*Test,!*ReliabilityTest"'
            }
        }

        stage('Reliability Testing') {
            steps {
                echo 'Running reliability tests for orders and notifications'
                bat 'mvn test "-Dtest=*ReliabilityTest"'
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

                    bat """java "-Dapp.config=config/${params.APP_ENV}.properties" -jar target/online-store-1.0-SNAPSHOT.jar --check-config"""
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
                        bat """@echo off java "-Dapp.config=config/${params.APP_ENV}.properties" -jar target/online-store-1.0-SNAPSHOT.jar --check-admin"""
                    }
                }
            }
        }

        stage('Check Deployment Access') {
            steps {
                bat 'whoami'

                bat '''
                    if not exist "%DEPLOY_DIR%" mkdir "%DEPLOY_DIR%"
                    if not exist "%DEPLOY_DIR%" exit /b 1
                '''

                bat '''
                    echo Jenkins access OK > "%DEPLOY_DIR%\\access-test.txt"
                    if errorlevel 1 exit /b 1
                '''

                bat 'type "%DEPLOY_DIR%\\access-test.txt"'

                bat 'del "%DEPLOY_DIR%\\access-test.txt"'

                bat 'java -version'
            }
        }

        stage('Deploy') {
            steps {
                script {
                    env.BACKUP_CREATED = 'false'
                    env.DEPLOY_STARTED = 'false'
                }

                bat '''
                    @echo off

                    echo Checking build artifact...

                    if not exist "target\\online-store-1.0-SNAPSHOT.jar" exit /b 1
                    if not exist "config\\dev.properties" exit /b 1
                    if not exist "config\\test.properties" exit /b 1

                    echo Preparing deployment directory...

                    if not exist "%DEPLOY_DIR%" (
                        mkdir "%DEPLOY_DIR%" || exit /b 1
                    )

                    if not exist "%DEPLOY_DIR%\\config" (
                        mkdir "%DEPLOY_DIR%\\config" || exit /b 1
                    )

                    if not exist "%DEPLOY_DIR%\\backup" (
                        mkdir "%DEPLOY_DIR%\\backup" || exit /b 1
                    )
                '''

                script {
                    if (fileExists("${env.DEPLOY_DIR}/application.jar")) {

                        echo 'Saving previous application version...'

                        bat '''
                            @echo off

                            copy /Y "%DEPLOY_DIR%\\application.jar" "%DEPLOY_DIR%\\backup\\previous-application.jar" || exit /b 1

                            fc /b "%DEPLOY_DIR%\\application.jar" "%DEPLOY_DIR%\\backup\\previous-application.jar" || exit /b 1

                            echo BACKUP CREATED SUCCESSFULLY
                        '''

                        env.BACKUP_CREATED = 'true'

                    } else {
                        echo 'First deployment. No previous version.'
                    }

                    env.DEPLOY_STARTED = 'true'
                }

                bat '''
                    @echo off

                    echo Deploying application...

                    copy /Y "target\\online-store-1.0-SNAPSHOT.jar" "%DEPLOY_DIR%\\application.jar" || exit /b 1

                    echo Copying configuration files...

                    copy /Y "config\\dev.properties" "%DEPLOY_DIR%\\config\\dev.properties" || exit /b 1

                    copy /Y "config\\test.properties" "%DEPLOY_DIR%\\config\\test.properties" || exit /b 1

                    if not exist "%DEPLOY_DIR%\\application.jar" exit /b 1
                    if not exist "%DEPLOY_DIR%\\config\\dev.properties" exit /b 1
                    if not exist "%DEPLOY_DIR%\\config\\test.properties" exit /b 1

                    echo DEPLOYMENT COMPLETED
                '''
            }
        }

        stage('Run and Verify') {
            steps {
                echo "Selected environment: ${params.APP_ENV}"

                bat '''
                    @echo off

                    echo Checking deployed application...

                    if not exist "%DEPLOY_DIR%\\application.jar" (
                        echo ERROR: Application JAR not found
                        exit /b 1
                    )

                    if not exist "%DEPLOY_DIR%\\config\\%APP_ENV%.properties" (
                        echo ERROR: Configuration file not found
                        exit /b 1
                    )

                    echo Starting application...
                    echo Environment: %APP_ENV%

                    java "-Dapp.config=%DEPLOY_DIR%\\config\\%APP_ENV%.properties" -jar "%DEPLOY_DIR%\\application.jar" --smoke-test

                    if errorlevel 1 (
                        echo APPLICATION VERIFICATION FAILED
                        exit /b 1
                    )

                    echo APPLICATION VERIFICATION SUCCESSFUL
                '''
            }
        }
    }

    post {
        failure {
            script {
                if (env.DEPLOY_STARTED == 'true') {

                    echo 'Deployment failed.'

                    if (env.BACKUP_CREATED == 'true') {

                        echo 'ROLLBACK STARTED'

                        bat '''
                            @echo off

                            if not exist "%DEPLOY_DIR%\\backup\\previous-application.jar" (
                                echo ERROR: Backup file not found
                                exit /b 1
                            )

                            echo Restoring previous application version...

                            copy /Y "%DEPLOY_DIR%\\backup\\previous-application.jar" "%DEPLOY_DIR%\\application.jar" || exit /b 1

                            fc /b "%DEPLOY_DIR%\\backup\\previous-application.jar" "%DEPLOY_DIR%\\application.jar" || exit /b 1

                            echo PREVIOUS VERSION RESTORED

                            echo Checking restored application...

                            java "-Dapp.config=%DEPLOY_DIR%\\config\\%APP_ENV%.properties" -jar "%DEPLOY_DIR%\\application.jar" --smoke-test

                            if errorlevel 1 (
                                echo RESTORED APPLICATION VERIFICATION FAILED
                                exit /b 1
                            )

                            echo ROLLBACK COMPLETED SUCCESSFULLY
                        '''

                    } else {
                        echo 'Rollback impossible. No previous version available.'
                    }

                } else {
                    echo 'Deployment was not started. Rollback is not required.'
                }
            }
        }

        success {
            echo 'PIPELINE COMPLETED SUCCESSFULLY'
        }
    }
}