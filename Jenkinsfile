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

        stage('Docker Permission Check') {
            steps {
                sh '''
                    whoami
                    id
                    ls -l /var/run/docker.sock
                    docker ps -a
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
                    if (!containerPort || containerPort == 'null') {
                        containerPort = "7070"
                    }
                    // Spring placeholders are not shell expressions.
                    if (containerPort == '${SERVER_PORT:7070}') {
                        containerPort = '7070'
                    }
                    def portOverride = sh(
                        script: '''set +x
                            awk '/^SERVER_PORT=/ {port=substr($0,13)} END {print port}' /etc/fz/eureka.env
                        ''',
                        returnStdout: true
                    ).trim()
                    containerPort = portOverride ?: containerPort
                    if (!(containerPort ==~ /[1-9][0-9]{0,4}/) || containerPort.toInteger() > 65535) {
                        error 'SERVER_PORT must be a number between 1 and 65535'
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

        stage('Build with Jib') {
            steps {
                script {
                    def image = "${env.IMAGE_NAME}:${env.IMAGE_TAG}"
                    sh "chmod +x gradlew && ./gradlew --no-daemon clean jibDockerBuild --image=${image}"
                }
            }
        }


        stage('Run Docker Container') {
            steps {
                script {
                    def containerName = env.CONTAINER_NAME
                    def containerPort = env.CONTAINER_PORT
                    def springProfile = env.SPRING_PROFILE
                    def image = "${env.IMAGE_NAME}:${env.IMAGE_TAG}"

                    sh """
                        docker network inspect fz-network >/dev/null 2>&1 || docker network create fz-network
                        if docker inspect ${containerName} >/dev/null 2>&1; then
                            docker rm -f ${containerName}
                        fi
                        docker run -d --name ${containerName} \\
                        --network fz-network \\
                        --network-alias eureka \\
                        -p ${containerPort}:${containerPort} \\
                        --env-file /etc/fz/eureka.env \\
                        -e SPRING_PROFILES_ACTIVE=${springProfile} \\
                        -e SERVER_PORT=${containerPort} \\
                        ${image}
                    """
                }
            }
        }
    }
}
