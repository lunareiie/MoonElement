git switch deep-violet
git fetch upstream
git merge upstream/main

# Then build, test, and git push origin deep-violet.

# If there's a conflict, git status lists the files. They're most likely to be theme, settings or room list code. Fix the sections marked <<<<<<<, then git add each file and git commit. To back out instead, run git merge --abort.
