#!/bin/bash
set -e

# 1. Run the actual changeset versioning
pnpm changeset version

# 2. Sync to pom.xml files
PACKAGE_VERSION=$(jq -r '.version' package.json)
echo "Syncing pom.xml versions to $PACKAGE_VERSION"

# Update root pom.xml and submodules
mvn versions:set -DnewVersion="$PACKAGE_VERSION" -DgenerateBackupPoms=false || true

# 3. Explicitly stage pom.xml files
git add pom.xml monocloud-spring-boot-starter/pom.xml samples/spring-boot-sample/pom.xml
