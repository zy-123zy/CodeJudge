FROM gcc:11

# Install basic utilities and create non-root user
RUN apt-get update && apt-get install -y --no-install-recommends \
    procps \
    && rm -rf /var/lib/apt/lists/* \
    && adduser --disabled-password --gecos '' nobody

WORKDIR /app

# Set non-root user
USER nobody

# Default command
CMD ["/bin/bash"]
