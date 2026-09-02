require "sinatra"     # modo clássico: define rotas no topo e sobe o servidor sozinho

get "/" do
    "ok"              # corpo da resposta para get
end