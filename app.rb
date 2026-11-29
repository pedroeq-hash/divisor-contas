$LOAD_PATH.unshift File.expand_path("lib", __dir__)

require "sinatra"
require "securerandom"
require "socket"
require "json_store"
require "nfce_reader"

set :bind, "0.0.0.0"
set :port, ENV.fetch("PORT", 4567).to_i

STORE = JsonStore.new(ENV.fetch("DIVISOR_DATA", File.expand_path("data/state.json", __dir__)))
TRAVA = Mutex.new

class EntradaInvalida < StandardError; end

helpers do
  def h(texto) = Rack::Utils.escape_html(texto.to_s)

  def novo_id = SecureRandom.hex(4)

  def data_br(data) = data.strftime("%d/%m/%Y")
  def dia_mes(data) = data.strftime("%d/%m")

  ICONES = {
    voltar: '<path d="M15 18l-6-6 6-6"/>',
    seguir: '<path d="M9 6l6 6-6 6"/>',
    mais: '<path d="M12 5v14M5 12h14"/>',
    fechar: '<path d="M6 6l12 12M18 6L6 18"/>',
    seta: '<path d="M5 12h14M13 6l6 6-6 6"/>',
    camera: '<path d="M4 8h3l2-3h6l2 3h3v11H4z"/><circle cx="12" cy="13" r="3.5"/>',
    link: '<path d="M10 14a4 4 0 0 0 5.7 0l3-3a4 4 0 0 0-5.7-5.7l-1 1"/><path d="M14 10a4 4 0 0 0-5.7 0l-3 3a4 4 0 0 0 5.7 5.7l1-1"/>',
    lapis: '<path d="M4 20h4L19 9l-4-4L4 16z"/>',
    lixo: '<path d="M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3"/>',
    copiar: '<rect x="8" y="8" width="12" height="12" rx="2"/><path d="M16 8V5a1 1 0 0 0-1-1H5a1 1 0 0 0-1 1v10a1 1 0 0 0 1 1h3"/>',
    arquivar: '<rect x="4" y="4" width="16" height="16" rx="3"/><path d="M9 12l2 2 4-4"/>',
    ok: '<path d="M5 12.5l4.5 4.5L19 7.5"/>',
    alerta: '<path d="M12 3.5l9.5 16.5h-19z"/><path d="M12 10v4.5M12 17.5v.5"/>',
    erro: '<circle cx="12" cy="12" r="9"/><path d="M12 7.5v5.5M12 16.5v.5"/>',
    lua: '<path d="M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5z"/>',
    contas: '<rect x="3" y="5" width="18" height="14" rx="2.5"/><path d="M3 10h18"/>',
    pessoas: '<circle cx="9" cy="8" r="3.5"/><path d="M2.5 20a6.5 6.5 0 0 1 13 0"/><path d="M16 4.6a3.5 3.5 0 0 1 0 6.8M18 14.2a6.5 6.5 0 0 1 3.5 5.8"/>',
    historico: '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>'
  }.freeze

  def icone(nome, tamanho: 22)
    %(<svg width="#{tamanho}" height="#{tamanho}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">#{ICONES.fetch(nome)}</svg>)
  end

  # Frase curta para o cartão da conta: quem deve o quê
  def resumo(tab)
    transferencias = tab.transfers
    case transferencias.size
    when 0 then tab.purchases.empty? ? "Nenhuma compra ainda" : "Tudo quite"
    when 1
      t = transferencias.first
      "#{t.from} paga #{t.amount} a #{t.to}"
    else "#{transferencias.size} transferências para quitar"
    end
  end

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

  # apagar: url do POST que apaga a compra (só na edição)
  def form_compra(tab, action:, rascunho:, botao:, apagar: nil)
    erb :_compra_form, layout: false,
                       locals: { tab: tab, action: action, rascunho: rascunho, botao: botao, apagar: apagar }
  end

  # Cabeçalho das telas internas: voltar + contexto + título (+ menu opcional)
  def topo(voltar:, contexto:, titulo:, menu: nil)
    erb :_topo, layout: false, locals: { voltar: voltar, contexto: contexto, titulo: titulo, menu: menu }
  end

  # Cabeçalho das telas principais (Contas, Pessoas, Histórico)
  def topo_principal(titulo)
    erb :_topo_principal, layout: false, locals: { titulo: titulo }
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
  @aba = :contas
  @abertas = estado[:tabs].select(&:open?)
  erb :index
end

get "/people" do
  @aba = :pessoas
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
    falhar("A conta precisa de nome e de pelo menos um membro.", "/tabs/new") if nome.empty? || membros.empty?
    tab = Tab.new(id: novo_id, name: nome, members: membros)
    e[:tabs] << tab
    tab.id
  end
  redirect "/tabs/#{tab_id}"
end

get "/tabs" do
  @aba = :historico
  @tabs = estado[:tabs].sort_by { |t| [t.open? ? 0 : 1, -(t.closed_at || t.created_at).to_i] }
  erb :tabs
end

# Precisa vir antes de "/tabs/:id", senão "new" vira um id
get "/tabs/new" do
  @estado = estado
  @modelo = @estado[:tabs].find { |t| t.id == params[:dup] }
  erb :nova_conta
end

get "/tabs/:id" do
  @tab = achar_tab(estado, params[:id])
  erb :tab
end

get "/tabs/:id/purchases/new" do
  @tab = achar_tab(estado, params[:id])
  redirect "/tabs/#{@tab.id}" if @tab.closed?
  erb :nova_compra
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
  erb :nova_compra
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
