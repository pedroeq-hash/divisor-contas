$LOAD_PATH.unshift File.expand_path("lib", __dir__)

require "sinatra"
require "securerandom"
require "socket"
require "json_store"
require "nfce_reader"

set :bind, "0.0.0.0"
set :port, 4567

STORE = JsonStore.new(ENV.fetch("DIVISOR_DATA", File.expand_path("data/state.json", __dir__)))
TRAVA = Mutex.new

class EntradaInvalida < StandardError; end

helpers do
  def h(texto) = Rack::Utils.escape_html(texto.to_s)

  def novo_id = SecureRandom.hex(4)

  def data_br(data) = data.strftime("%d/%m/%Y")

  # Lê o estado; com bloco, deixa o bloco alterar e grava no fim (tudo sob a trava)
  def estado
    TRAVA.synchronize do
      atual = STORE.load
      next atual unless block_given?

      resultado = yield atual
      STORE.save(**atual)
      resultado
    end
  end

  def achar_tab(estado_atual, id)
    estado_atual[:tabs].find { |t| t.id == id } or halt 404, "Conta não encontrada"
  end

  # Aceita "12", "12,5", "12,50", "12.50", "R$ 1.234,56"
  def parse_valor(texto)
    limpo = texto.to_s.gsub(/R\$|\s/, "")
    limpo = limpo.delete(".") if limpo.include?(",")
    limpo = limpo.sub(/[.,](\d)\z/) { ",#{$1}0" }
    Money.parse(limpo)
  rescue ArgumentError
    raise EntradaInvalida, "Valor inválido: \"#{texto}\""
  end

  # Dados que pré-preenchem o form de compra
  def rascunho_vazio(tab)
    todos = tab.members.map(&:id)
    { payer_id: nil, date: Date.today, store: nil,
      items: [{ description: nil, amount: nil, participant_ids: todos }] }
  end

  def rascunho_de(compra)
    { payer_id: compra.payer.id, date: compra.date, store: compra.store,
      items: compra.items.map do |i|
        { description: i.description, amount: i.amount, participant_ids: i.participants.map(&:id) }
      end }
  end

  def form_compra(tab, action:, rascunho:, botao:)
    erb :_compra_form, layout: false, locals: { tab: tab, action: action, rascunho: rascunho, botao: botao }
  end

  def falhar(mensagem, voltar)
    halt 422, erb(:erro, locals: { mensagem: mensagem, voltar: voltar })
  end

  # Monta uma Purchase com os campos do form de compra (criação e edição)
  def compra_dos_params(tab, id)
    por_id = tab.members.to_h { |m| [m.id, m] }
    pagador = por_id[params[:payer_id]] or raise EntradaInvalida, "Escolha quem pagou."

    linhas = (params[:items] || {}).values.reject { |l| l["amount"].to_s.strip.empty? }
    raise EntradaInvalida, "Informe pelo menos um item com valor." if linhas.empty?

    itens = linhas.map do |linha|
      participantes = Array(linha["participant_ids"]).filter_map { |pid| por_id[pid] }
      descricao = linha["description"].to_s.strip
      raise EntradaInvalida, "Marque quem participa de \"#{descricao.empty? ? 'item' : descricao}\"." if participantes.empty?

      valor = parse_valor(linha["amount"])
      raise EntradaInvalida, "Valor precisa ser maior que zero." unless valor.positive?

      Item.new(description: descricao.empty? ? "Item" : descricao, amount: valor, participants: participantes)
    end

    data = begin
      Date.iso8601(params[:date].to_s)
    rescue Date::Error
      Date.today
    end
    loja = params[:store].to_s.strip
    Purchase.new(id: id, payer: pagador, date: data, items: itens, store: loja.empty? ? nil : loja)
  end
end

get "/" do
  @estado = estado
  @abertas = @estado[:tabs].select(&:open?)
  @modelo = @estado[:tabs].find { |t| t.id == params[:dup] }
  erb :index
end

get "/people" do
  @estado = estado
  erb :people
end

post "/people" do
  nome = params[:name].to_s.strip
  estado do |e|
    falhar("Nome vazio ou já cadastrado.", "/") if nome.empty? || e[:people].any? { |p| p.name.casecmp?(nome) }
    e[:people] << Person.new(id: novo_id, name: nome)
  end
  redirect(request.referer || "/")
end

# Renomear: troca o Person por um novo com o mesmo id; as contas guardam só o id
post "/people/:id" do
  nome = params[:name].to_s.strip
  estado do |e|
    posicao = e[:people].index { |p| p.id == params[:id] } or halt 404, "Pessoa não encontrada"
    outra = e[:people].any? { |p| p.id != params[:id] && p.name.casecmp?(nome) }
    falhar("Nome vazio ou já usado por outra pessoa.", "/people") if nome.empty? || outra
    e[:people][posicao] = Person.new(id: params[:id], name: nome)
  end
  redirect "/people"
end

post "/people/:id/delete" do
  estado do |e|
    pessoa = e[:people].find { |p| p.id == params[:id] } or halt 404, "Pessoa não encontrada"
    contas = e[:tabs].select { |t| t.members.include?(pessoa) }.map(&:name)
    unless contas.empty?
      falhar("#{pessoa.name} participa de: #{contas.join(', ')}. Só dá para excluir quem não está em nenhuma conta.", "/people")
    end
    e[:people].delete(pessoa)
  end
  redirect "/people"
end

post "/tabs" do
  nome = params[:name].to_s.strip
  ids = Array(params[:member_ids])
  tab_id = estado do |e|
    membros = e[:people].select { |p| ids.include?(p.id) }
    if nome.empty? || membros.empty?
      halt 422, erb(:erro, locals: { mensagem: "A conta precisa de nome e de pelo menos um membro.", voltar: "/" })
    end
    tab = Tab.new(id: novo_id, name: nome, members: membros)
    e[:tabs] << tab
    tab.id
  end
  redirect "/tabs/#{tab_id}"
end

get "/tabs" do
  @tabs = estado[:tabs].sort_by { |t| [t.open? ? 0 : 1, -(t.closed_at || t.created_at).to_i] }
  erb :tabs
end

get "/tabs/:id" do
  @tab = achar_tab(estado, params[:id])
  erb :tab
end

post "/tabs/:id/purchases" do
  begin
    estado do |e|
      tab = achar_tab(e, params[:id])
      tab.add_purchase(compra_dos_params(tab, novo_id))
    end
  rescue EntradaInvalida, ArgumentError => erro
    falhar(erro.message, "/tabs/#{params[:id]}")
  end
  redirect "/tabs/#{params[:id]}"
end

# Lê a NFC-e pelo link do QR e devolve a página da conta com o form preenchido (não grava nada)
post "/tabs/:id/nfce" do
  @tab = achar_tab(estado, params[:id])
  falhar("A conta está fechada.", "/tabs/#{@tab.id}") if @tab.closed?
  unless NfceReader.url_permitida?(params[:url])
    falhar("Este link não é de uma NFC-e de Sergipe. Por enquanto só leio notas da Sefaz-SE.", "/tabs/#{@tab.id}")
  end

  begin
    nota = NfceReader.parse(NfceReader.fetch(params[:url].to_s))
  rescue NfceReader::Erro => erro
    falhar("Não consegui ler esta nota: #{erro.message} Tente de novo ou lance na mão.", "/tabs/#{@tab.id}")
  end

  todos = @tab.members.map(&:id)
  @rascunho = { payer_id: nil, date: nota[:date] || Date.today, store: nota[:store],
                items: nota[:items].map { |i| i.merge(participant_ids: todos) } }
  soma = nota[:items].sum(Money.zero) { |i| i[:amount] }
  if nota[:total] && nota[:total] != soma
    @aviso_nota = "Os itens somam #{soma}, mas o valor pago foi #{nota[:total]} (desconto ou acréscimo). Ajuste algum item antes de lançar."
  end
  @nota_lida = true
  erb :tab
end

get "/tabs/:id/purchases/:purchase_id/edit" do
  @tab = achar_tab(estado, params[:id])
  @compra = @tab.purchases.find { |c| c.id == params[:purchase_id] } or halt 404, "Compra não encontrada"
  erb :editar_compra
end

post "/tabs/:id/purchases/:purchase_id" do
  begin
    estado do |e|
      tab = achar_tab(e, params[:id])
      tab.replace_purchase(compra_dos_params(tab, params[:purchase_id]))
    end
  rescue EntradaInvalida, ArgumentError => erro
    falhar(erro.message, "/tabs/#{params[:id]}")
  end
  redirect "/tabs/#{params[:id]}"
end

post "/tabs/:id/purchases/:purchase_id/delete" do
  estado { |e| achar_tab(e, params[:id]).remove_purchase(params[:purchase_id]) }
  redirect "/tabs/#{params[:id]}"
rescue ArgumentError => erro
  halt 422, erb(:erro, locals: { mensagem: erro.message, voltar: "/tabs/#{params[:id]}" })
end

post "/tabs/:id/close" do
  estado { |e| achar_tab(e, params[:id]).close! }
  redirect "/tabs/#{params[:id]}"
rescue ArgumentError => erro
  halt 422, erb(:erro, locals: { mensagem: erro.message, voltar: "/tabs/#{params[:id]}" })
end

if __FILE__ == $0
  ip = Socket.ip_address_list.find(&:ipv4_private?)&.ip_address
  puts "\n  Divisor de Contas"
  puts "  No PC:      http://localhost:#{settings.port}"
  puts "  No celular: http://#{ip}:#{settings.port}" if ip
  puts
end
