#!/bin/bash

# Exit on error
set -e

# Build the application
mvn clean package -DskipTests

# Build Docker image
echo "Building Docker image..."
docker build -t scrape-scheduler:latest .

# Load the image into the local Kubernetes cluster (for Docker Desktop with Kubernetes)
echo "Loading Docker image into Kubernetes..."
kubectl delete deployment scrape-scheduler || true
kubectl apply -f k8s/

# Wait for the deployment to be ready
echo "Waiting for deployment to be ready..."
kubectl wait --for=condition=available --timeout=300s deployment/scrape-scheduler

echo "Deployment complete!"
echo "To access the application, use port-forwarding:"
echo "kubectl port-forward svc/scrape-scheduler 8080:80"
