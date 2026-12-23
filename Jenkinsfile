pipeline {
    agent {
        docker {
            image 'eclipse-temurin:24-jdk'
            args '''
                --user root
                -v /var/run/docker.sock:/var/run/docker.sock
                -v /etc/fz/eureka.env:/etc/fz/eureka.env:ro
            '''.stripIndent()
        }
    }

    parameters {
        string(name: 'ENV_NAME', defaultValue: 'dev', description: 'Environment profile (dev, staging, prod, etc.)')
    }

    environment {
        HOME = "/root"
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Install Tools') {
            steps {
                sh '''
                    apt-get update
                    apt-get install -y docker.io curl
                    curl -sSLo /usr/bin/yq https://github.com/mikefarah/yq/releases/latest/download/yq_linux_amd64
                    chmod +x /usr/bin/yq
                    docker --version
                    yq --version
                '''
            }
        }

        stage('Extract Configuration') {
            steps {
                script {
                    def profile = params.ENV_NAME?.trim()
                    if (!profile) {
                        error "❌ ENV_NAME is not set!"
                    }

                    def ymlFile = "src/main/resources/application-${profile}.yaml"
                    def defaultYmlFile = "src/main/resources/application.yaml"

                    def exists = sh(script: "[ -f ${ymlFile} ] && echo yes || echo no", returnStdout: true).trim()
                    if (exists != "yes") {
                        echo "⚠️ ${ymlFile} not found. Falling back to ${defaultYmlFile}"
                        ymlFile = defaultYmlFile
                    } else {
                        echo "✅ Using profile-specific config: ${ymlFile}"
                    }

                    def appName = sh(script: "yq '.spring.application.name' ${ymlFile}", returnStdout: true).trim()
                    def containerPort = sh(script: "yq '.server.port' ${ymlFile}", returnStdout: true).trim()
                    def imageName = sh(script: "yq '.spring.application.name' ${ymlFile}", returnStdout: true).trim()
                    def imageTag = profile

                    if (!imageName || imageName == "null") {
                        imageName = sh(script: "sh ./gradlew --no-daemon -q printArtifactId", returnStdout: true).trim()
                    }
                    if (!containerPort) {
                        containerPort = "7070"
                    }

                    env.APP_NAME = appName && appName != "null" ? appName : imageName
                    env.IMAGE_NAME = imageName
                    env.IMAGE_TAG = imageTag
                    env.CONTAINER_NAME = "${imageName}-${imageTag}"
                    env.CONTAINER_PORT = containerPort
                    env.SPRING_PROFILE = profile

                    echo "✔ ENV_NAME: ${profile}"
                    echo "✔ APP_NAME: ${env.APP_NAME}"
                    echo "✔ IMAGE_NAME: ${env.IMAGE_NAME}"
                    echo "✔ IMAGE_TAG: ${env.IMAGE_TAG}"
                    echo "✔ CONTAINER_PORT: ${env.CONTAINER_PORT}"
                }
            }
        }

        stage('Build Docker Image') {
            steps {
                sh """
                    docker build --tag ${IMAGE_NAME}:${IMAGE_TAG} .
                """
            }
        }


        stage('Run Docker Container') {
            steps {
                sh """
                    if docker inspect ${env.CONTAINER_NAME} >/dev/null 2>&1; then
                        docker rm -f ${env.CONTAINER_NAME}
                    fi
                    docker run -d --name ${env.CONTAINER_NAME} \\
                        -p ${env.CONTAINER_PORT}:${env.CONTAINER_PORT} \\
                        --env-file /etc/fz/eureka.env \\
                        -e SPRING_PROFILES_ACTIVE=${env.SPRING_PROFILE} \\
                        -e SERVER_PORT=${env.CONTAINER_PORT} \\
                        ${env.IMAGE_NAME}:${env.IMAGE_TAG}
                """
            }
        }
    }
}
