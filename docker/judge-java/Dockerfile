FROM openjdk:17-slim

# Create non-root user for security
RUN adduser --disabled-password --gecos '' nobody

WORKDIR /app

# Set non-root user
USER nobody

# Default command: compile and run Java code
# The sandbox mounts code to /app/code and runs via docker exec
CMD ["/bin/bash"]
