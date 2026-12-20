#!/data/data/com.termux/files/usr/bin/bash
set -e
pkg update -y && pkg install -y git gh
gh auth status >/dev/null 2>&1 || gh auth login
git config user.name  >/dev/null || git config --global user.name  "mertcakh2-cmd"
[ -d .git ] || git init -b main
git add -A && git commit -m "Initial SwiftDroid commit" || true
gh repo create mertcakh2-cmd/swiftdroid --public --source=. --remote=origin --push \
  --description "Swift for Android: Gradle (KTS) plugin + Maven publishing"
git tag v0.1.0 && git push origin v0.1.0   # triggers the publish workflow
gh release list --limit 1 || true
echo "Done: https://github.com/mertcakh2-cmd/swiftdroid/actions"
