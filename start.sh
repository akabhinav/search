#!/bin/bash

echo "========================================="
echo "   QuantumSearch - Starting Services   "
echo "========================================="
echo ""

# Colors
GREEN='\033[0;32m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Check Java version
echo "Checking Java version..."
java -version 2>&1 | grep "version" | awk -F '"' '{print $2}'
if [ $? -ne 0 ]; then
    echo "ERROR: Java not found. Please install Java 21 or higher."
    exit 1
fi

# Build the project
echo -e "\n${BLUE}Building QuantumSearch...${NC}"
mvn clean install -DskipTests

if [ $? -ne 0 ]; then
    echo "ERROR: Build failed. Please check the error messages above."
    exit 1
fi

echo -e "\n${GREEN}✓ Build successful!${NC}"

# Start the web application
echo -e "\n${BLUE}Starting QuantumSearch Web Interface...${NC}"
echo "This will start on http://localhost:9090"
echo ""
echo "To start the REST API (port 8080), run:"
echo "  cd quantum-search-api && mvn spring-boot:run"
echo ""
echo "Press Ctrl+C to stop the server"
echo ""

cd quantum-search-web
mvn spring-boot:run
