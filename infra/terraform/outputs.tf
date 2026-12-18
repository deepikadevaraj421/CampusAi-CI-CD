output "backend_repository_name" {
  description = "ECR repository name for backend (set as ECR_BACKEND_REPOSITORY in GitHub)"
  value       = aws_ecr_repository.backend.name
}

output "backend_repository_url" {
  description = "Full ECR URL for backend image"
  value       = aws_ecr_repository.backend.repository_url
}

output "frontend_repository_name" {
  description = "ECR repository name for frontend (set as ECR_FRONTEND_REPOSITORY in GitHub)"
  value       = aws_ecr_repository.frontend.name
}

output "frontend_repository_url" {
  description = "Full ECR URL for frontend image"
  value       = aws_ecr_repository.frontend.repository_url
}
