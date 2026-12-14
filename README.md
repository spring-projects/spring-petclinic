# Spring PetClinic CI/CD Deployment on AWS EKS

## Project Overview

This project demonstrates an end-to-end CI/CD pipeline for deploying the Spring PetClinic application on Amazon EKS using Jenkins, Docker, Kubernetes, and AWS services.

## Architecture

```text
GitHub
   ↓
Jenkins
   ↓
Maven Build
   ↓
Docker Image
   ↓
Amazon ECR
   ↓
Amazon EKS
   ↓
AWS Load Balancer
   ↓
Users
```

## Technologies Used

- **Cloud:** AWS EKS, ECR, EC2, VPC
- **CI/CD:** Jenkins, Git, GitHub
- **Containers:** Docker, Kubernetes
- **Application:** Spring Boot, Maven, PostgreSQL

## Features

- Automated CI/CD pipeline using Jenkins
- Dockerized Spring Boot application
- Container images stored in Amazon ECR
- Kubernetes deployment on Amazon EKS
- Application exposed through an AWS Load Balancer
- GitHub integration for automated deployments
- Rolling updates with Kubernetes

## Deployment Workflow

1. Developer pushes code to GitHub
2. Jenkins pipeline is triggered
3. Maven builds the application
4. Docker image is created
5. Image is pushed to Amazon ECR
6. Kubernetes deployment is updated
7. Amazon EKS deploys the latest application version

## Jenkins Pipeline Stages

1. Checkout Source Code
2. Maven Build
3. Docker Image Build
4. Push Image to Amazon ECR
5. Deploy to Amazon EKS

## Kubernetes Resources

- Deployment
- Service (type LoadBalancer)
- ConfigMap
- Secret

## Screenshots

### Jenkins Pipeline Success

<!-- ![Jenkins Pipeline](screenshots/jenkins-pipeline.png) -->

### ECR Repository

<!-- ![ECR Repository](screenshots/ecr-repository.png) -->

### Spring PetClinic Application

<!-- ![PetClinic Application](screenshots/petclinic-app.png) -->

## Learning Outcomes

- Built a complete CI/CD pipeline using Jenkins
- Gained hands-on experience with Docker and Kubernetes
- Learned Amazon EKS and ECR deployment strategies
- Implemented automated application delivery on AWS

## Challenges Faced

- Resolved EKS node group provisioning issues
- Fixed security group connectivity problems
- Troubleshot Kubernetes service exposure
- Solved image versioning and deployment update issues
- Debugged Thymeleaf template rendering behavior

## Author

**Sai Manikya Teja Gundubogula**

- LinkedIn: [linkedin.com/in/gsmteja](https://linkedin.com/in/gsmteja)
- GitHub: [github.com/gsmteja](https://github.com/gsmteja)
