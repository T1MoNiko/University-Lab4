pipeline {
    agent any

    parameters {
        choice(
            name: 'APP_ENV',
            choices: ['dev', 'test'],
            description: 'Configuration environment used for deployment and verification'
        )
    }

    environment {
        DEPLOY_DIR = 'C:\\UniversityDeployment'
        CONFIG_DIR = 'config'
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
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
                bat 'mvn test -Dtest=EnrollmentServiceTest'
            }
            post {
                always {
                    junit 'target/surefire-reports/*.xml'
                }
            }
        }

        stage('Reliability Testing') {
            steps {
                bat 'mvn "-Dtest=university.reliability.UniversityReliabilityTest,university.config.ApplicationConfigTest" test'
            }
        }

        stage('Package') {
            steps {
                bat 'mvn package -DskipTests'
            }
        }

        stage('Deploy') {
            steps {
                bat '''
                    if not exist "%DEPLOY_DIR%" mkdir "%DEPLOY_DIR%"
                    if not exist "%DEPLOY_DIR%\\config" mkdir "%DEPLOY_DIR%\\config"
                    if not exist "%DEPLOY_DIR%\\backup" mkdir "%DEPLOY_DIR%\\backup"
                    if exist "%DEPLOY_DIR%\\application.jar" copy /Y "%DEPLOY_DIR%\\application.jar" "%DEPLOY_DIR%\\backup\\previous-application.jar"
                    copy /Y "target\\lab1-1.0-SNAPSHOT.jar" "%DEPLOY_DIR%\\application.jar"
                    copy /Y "config\\dev.properties" "%DEPLOY_DIR%\\config\\dev.properties"
                    copy /Y "config\\test.properties" "%DEPLOY_DIR%\\config\\test.properties"
                '''
            }
        }

        stage('Run and Verify') {
            steps {
                withCredentials([string(credentialsId: 'university-enrollment-key', variable: 'ENROLLMENT_ACCESS_KEY')]) {
                    bat '''
                        cd /d "%DEPLOY_DIR%"
                        java -jar application.jar --config config\\%APP_ENV%.properties --mode startup-check
                        if errorlevel 1 exit /b 1
                        java -jar application.jar --config config\\%APP_ENV%.properties --mode verify
                        if errorlevel 1 exit /b 1
                    '''
                }
            }
            post {
                failure {
                    bat '''
                        if exist "%DEPLOY_DIR%\\backup\\previous-application.jar" (
                            copy /Y "%DEPLOY_DIR%\\backup\\previous-application.jar" "%DEPLOY_DIR%\\application.jar"
                            echo Rollback completed: previous application.jar restored
                        ) else (
                            echo Rollback skipped: previous version was not found
                        )
                    '''
                }
            }
        }
    }
}
