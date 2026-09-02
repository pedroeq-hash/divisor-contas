require "rake/testtask"     # traz a classe TestTask, que já vem com o Rake

Rake::TestTask.new do |t|   # cria uma terefa chamada :test
    t.libs << "test" << "lib" # põe test/ no load path -> require "money" acha lib/money.rb
    t.test_files = FileList["test/**/*_test.rb"] # roda todo arquivo *_test.rb dentro de test/
end

task default: :test          # rodar "rake" sem argumento "rake test"