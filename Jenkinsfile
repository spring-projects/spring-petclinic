pipeline {
    agent any

    triggers {
        githubPush()
    }

    environment {
        ECR_REPOSITORY = 'petclinic'
        AWS_REGION     = 'us-west-2'
        IMAGE_TAG      = "${BUILD_NUMBER}"
	EKS_CLUSTER_NAME = 'EKS-demo'
        ACCOUNT_ID = '304318513506'
    }

    stages {

        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Get AWS Account ID') {
            steps {
                script {
                    env.ACCOUNT_ID = sh(
                        script: 'aws sts get-caller-identity --query Account --output text',
                        returnStdout: true
                    ).trim()

                    echo "AWS Account ID: ${env.ACCOUNT_ID}"
                }
            }
        }

        stage('Build Jar') {
            steps {
                sh './mvnw clean package -DskipTests -Dcheckstyle.skip=true'
            }
        }

        stage('Build Docker Image') {
            steps {
                sh """
                docker build -t ${ECR_REPOSITORY}:${IMAGE_TAG} .
                """
            }
        }

        stage('Login To ECR') {
            steps {
                sh """
                aws ecr get-login-password \
                --region ${AWS_REGION} | \
                docker login \
                --username AWS \
                --password-stdin \
                ${ACCOUNT_ID}.dkr.ecr.${AWS_REGION}.amazonaws.com
                """
            }
        }

        stage('Tag Docker Image') {
            steps {
                sh """
                docker tag ${ECR_REPOSITORY}:${IMAGE_TAG} \
                ${ACCOUNT_ID}.dkr.ecr.${AWS_REGION}.amazonaws.com/${ECR_REPOSITORY}:${IMAGE_TAG}
                """
            }
        }

        stage('Push Docker Image') {
            steps {
                sh """
                docker push ${ACCOUNT_ID}.dkr.ecr.${AWS_REGION}.amazonaws.com/${ECR_REPOSITORY}:${IMAGE_TAG}
                """
            }
        }
	stage('Deploy to EKS') {
 		 steps {
    			withCredentials([aws(credentialsId: 'aws-root',
        		accessKeyVariable: 'AWS_ACCESS_KEY_ID',
        		secretKeyVariable: 'AWS_SECRET_ACCESS_KEY')]) {
     			 sh """
      				aws sts get-caller-identity
     				 aws eks update-kubeconfig --region ${AWS_REGION} --name ${EKS_CLUSTER_NAME}
     				 kubectl set image deployment/petclinic petclinic=${ACCOUNT_ID}.dkr.ecr.${AWS_REGION}.amazonaws.com/${ECR_REPOSITORY}:${BUILD_NUMBER}
     				 kubectl rollout status deployment/petclinic
     			 """
   		 }
  		}
	}
    }
}

                
