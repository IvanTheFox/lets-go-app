@echo off
echo "Starting API trainslation on port 3000 with name <lets-go-app-server>..."
dns-sd -R "lets-go-app-server" "_http._tcp" "local" 3000