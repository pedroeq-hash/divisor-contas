source "https://rubygems.org"   # de onde baixar as gems

gem "sinatra", "~> 4.1"   # micro-framework web (rotas)
gem "puma"                # servitor http que roda o Sinatra
gem "rackup"              # sobe apps Rack; no Sinatra 4 virou gem separada
gem "rake"                # o executor de tarefas (lê o Rakefile)

group :development do
    gem "rerun"           # re-roda algo quando um arquivo muda
end

group :test do
    gem "minitest"         # framework de testes
    gem "rack-test"        # simula requisições http nos testes (camada web, M10)
end