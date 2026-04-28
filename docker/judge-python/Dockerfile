FROM python:3.10-slim

# Install dependencies and create non-root user
RUN pip install --no-cache-dir resource \
    && adduser --disabled-password --gecos '' nobody

WORKDIR /app

# Set non-root user
USER nobody

# Default command
CMD ["/bin/bash"]
