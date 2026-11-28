@echo off
rem Sobe o Divisor de Contas. Deixe esta janela aberta enquanto usar o app.
cd /d "%~dp0"
set "PATH=C:\Ruby40-x64\bin;%PATH%"
bundle exec ruby app.rb
pause
