# Upload Nexo Editor from an Android phone

GitHub Actions does not unpack a ZIP that is uploaded as a single repository file. The project files must be in the repository root, including the hidden `.github/workflows/android.yml` file.

## Option A — GitHub website

1. Create an empty repository called `Nexo-Editor`.
2. Extract `NexoEditor-Android-Project.zip` on your phone.
3. Open the extracted `NexoEditor` folder and upload its contents to the GitHub repository root. Make sure `.github/workflows/android.yml` is included.
4. Commit the uploaded files to the `main` branch.
5. Open **Actions → Build Nexo Editor APK → Run workflow**.

## Option B — Termux and Git

After extracting the ZIP, open Termux and change directory into the extracted `NexoEditor` project folder. Then run:

```bash
pkg update -y
pkg install git -y

git init -b main
git add .
git commit -m "Initial Nexo Editor Android project"
git remote add origin https://github.com/YOUR-USERNAME/Nexo-Editor.git
git push -u origin main
```

Replace `YOUR-USERNAME` with your own GitHub username. GitHub may ask you to authenticate when pushing. Never put your GitHub password or access token inside this project or commit it to the repository.

After the push, visit the repository's **Actions** tab. The workflow should start automatically. Once it completes successfully, download the `Nexo-Editor-debug-apk` artifact from that workflow run.
