#!/bin/bash
set -e

# Build the Docker image
echo "Building Docker image..."
docker build -t datatransform-worker:latest .

# Load the image into the local Kubernetes cluster (for Docker Desktop or Minikube)
if command -v minikube &> /dev/null; then
    echo "Minikube detected, loading image..."
    minikube image load datatransform-worker:latest
fi

# Create namespace if it doesn't exist
echo "Creating Kubernetes resources..."
kubectl apply -f k8s/namespace.yaml

# Apply configurations
echo "Applying configurations..."
kubectl apply -f k8s/config.yaml

# Deploy the application
echo "Deploying application..."
kubectl apply -f k8s/deployment.yaml

echo "Deployment complete!"
echo "Check the status with: kubectl get pods -n llmdata"
echo "View logs with: kubectl logs -f deployment/datatransform-worker -n llmdata"
echo "To scale manually: kubectl scale deployment/datatransform-worker --replicas=3 -n llmdata"
