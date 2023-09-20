# Pulling the maven image with our current versions
FROM openjdk:17-oracle
LABEL authors="David Petrov"

# Set the necessary build arguments
ARG API_PORT=8080
ARG DB_CONNECTION_URL
ARG ETH_NODE_URL

# Set the necessary environment variables
ENV API_PORT=${API_PORT}
ENV DB_CONNECTION_URL="${DB_CONNECTION_URL}"
ENV ETH_NODE_URL="${ETH_NODE_URL}"


# Exposing the API port
EXPOSE ${API_PORT}

# Setting up work directory
WORKDIR /app

# Copy the jar file into our app
COPY ./target/eth-0.0.1-SNAPSHOT.jar /app/eth_fetcher.jar

# Starting the application
CMD ["java", "-jar", "eth_fetcher.jar"]