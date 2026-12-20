# Как решён конфликт в README.md

Учебный конфликт воспроизведён в последней строке README. Обе ветки добавили статус сразу после описания приёма докладов.

- В develop проверка ещё шла.
- В feature/docs версия уже прошла проверку.

Команда Already up to date. в ветке feature/docs остановилась с CONFLICT. В ?? git-conflict.md файл получил отметку UU. После проверки CI и ручных тестов в файле оставлена строка «Статус проекта — версия 1.0 проверена». Удалены маркеры и устаревший вариант. Затем выполнены  и On branch feature/docs
Your branch is ahead of 'origin/feature/docs' by 2 commits.
  (use "git push" to publish your local commits)

Untracked files:
  (use "git add <file>..." to include in what will be committed)
	git-conflict.md

nothing added to commit but untracked files present (use "git add" to track).

[Коммит с решением de1d0e0](https://github.com/alil-sirazhutinov/itconf-system-3p3/commit/de1d0e0). Проверить обе исходные версии можно командой commit de1d0e0ee28cb45ae738676b8e8b535c7101dc67
Merge: abbf9b1 2dd528a
Author: Alil Sirazhutinov <246970187+alil-sirazhutinov@users.noreply.github.com>
Date:   Sun Dec 20 18:44:16 2026 +0300

    fix: согласовать статус версии в README после слияния develop

diff --git a/README.md b/README.md
remerge CONFLICT (content): Merge conflict in README.md
index b340841..451218f 100644
--- a/README.md
+++ b/README.md
@@ -1,8 +1,4 @@
 # IT-конференция
 
 Приём докладов от спикеров.
-<<<<<<< abbf9b1 (docs: отметить проверку версии с диаграммами)
 Статус проекта — версия 1.0 проверена.
-=======
-Статус проекта — идёт проверка перед выпуском.
->>>>>>> 2dd528a (docs: обозначить этап проверки перед релизом). После выпуска краткий README заменён полной инструкцией запуска.
