variable "aws_region" {
  description = "AWS region for the Amazon ECR repositories"
  type        = string
  default     = "ap-south-1"
}

variable "project_name" {
  description = "Project tag applied to ECR resources"
  type        = string
  default     = "campusone-ai"
}

variable "backend_repository_name" {
  description = "ECR repository name for the Spring Boot backend image"
  type        = string
  default     = "campusone-backend"
}

variable "frontend_repository_name" {
  description = "ECR repository name for the React/Nginx frontend image"
  type        = string
  default     = "campusone-frontend"
}

variable "max_tagged_images" {
  description = "Maximum number of tagged images retained by ECR lifecycle policy"
  type        = number
  default     = 10
}
