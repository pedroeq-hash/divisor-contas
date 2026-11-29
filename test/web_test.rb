require "test_helper"
require "tmpdir"

ENV["APP_ENV"] = "test"
ENV["DIVISOR_DATA"] = File.join(Dir.mktmpdir, "state.json")
require_relative "../app"
require "rack/test"

class WebTest < Minitest::Test
  include Rack::Test::Methods

  def app = Sinatra::Application

  def setup
    FileUtils.rm_f(Dir["#{ENV["DIVISOR_DATA"]}*"])
  end

  def criar_pessoas(*nomes)
    nomes.each { |nome| post "/people", name: nome }
    STORE.load[:people]
  end

  def criar_tab(nome, membros)
    post "/tabs", name: nome, member_ids: membros.map(&:id)
    STORE.load[:tabs].last
  end

  def lancar(tab, pagador, valor, participantes)
    post "/tabs/#{tab.id}/purchases", payer_id: pagador.id,
         items: { "0" => { amount: valor, participant_ids: participantes.map(&:id) } }
  end

  def test_renomear_pessoa_reflete_na_conta
    ana, bia = criar_pessoas("Ana", "Bia")
    tab = criar_tab("Casa", [ana, bia])

    post "/people/#{ana.id}", name: "Ana Paula"

    assert_equal %w[Ana\ Paula Bia], STORE.load[:people].map(&:name)
    assert_equal "Ana Paula", STORE.load[:tabs].first.members.first.name
    get "/tabs/#{tab.id}"
    assert_includes last_response.body, "Ana Paula"
  end

  def test_renomear_para_nome_de_outra_pessoa_da_erro
    ana, = criar_pessoas("Ana", "Bia")
    post "/people/#{ana.id}", name: "bia"

    assert_equal 422, last_response.status
    assert_equal %w[Ana Bia], STORE.load[:people].map(&:name)
  end

  def test_excluir_pessoa_sem_conta
    _, bia = criar_pessoas("Ana", "Bia")
    post "/people/#{bia.id}/delete"

    assert_equal %w[Ana], STORE.load[:people].map(&:name)
  end

  def test_excluir_membro_de_conta_da_erro
    ana, = criar_pessoas("Ana")
    criar_tab("Casa", [ana])
    post "/people/#{ana.id}/delete"

    assert_equal 422, last_response.status
    assert_includes last_response.body, "Casa"
    assert_equal %w[Ana], STORE.load[:people].map(&:name)
  end

  def test_pagina_de_pessoas
    criar_pessoas("Ana", "Bia")
    get "/people"
    assert last_response.ok?
    assert_includes last_response.body, "Bia"
  end

  def test_editar_compra_muda_o_saldo
    ana, bia = criar_pessoas("Ana", "Bia")
    tab = criar_tab("Casa", [ana, bia])
    lancar(tab, ana, "100", [ana, bia])
    compra = STORE.load[:tabs].first.purchases.first

    get "/tabs/#{tab.id}/purchases/#{compra.id}/edit"
    assert last_response.ok?
    assert_includes last_response.body, "R$ 100,00"

    post "/tabs/#{tab.id}/purchases/#{compra.id}", payer_id: ana.id, date: "2026-11-27",
         items: { "0" => { description: "Mercado", amount: "10", participant_ids: [ana.id, bia.id] } }

    salvo = STORE.load[:tabs].first
    assert_equal [compra.id], salvo.purchases.map(&:id)
    assert_equal Date.new(2026, 11, 27), salvo.purchases.first.date
    assert_equal({ ana => Money.new(500), bia => Money.new(-500) }, salvo.balances)
  end

  def test_editar_compra_com_conta_fechada_da_erro
    ana, = criar_pessoas("Ana")
    tab = criar_tab("Casa", [ana])
    lancar(tab, ana, "10", [ana])
    compra = STORE.load[:tabs].first.purchases.first
    post "/tabs/#{tab.id}/close"

    post "/tabs/#{tab.id}/purchases/#{compra.id}", payer_id: ana.id,
         items: { "0" => { amount: "5", participant_ids: [ana.id] } }

    assert_equal 422, last_response.status
    assert_equal Money.new(1000), STORE.load[:tabs].first.total
  end

  def test_linha_de_item_vazia_e_ignorada
    ana, = criar_pessoas("Ana")
    tab = criar_tab("Casa", [ana])

    post "/tabs/#{tab.id}/purchases", payer_id: ana.id, items: {
      "0" => { amount: "10", participant_ids: [ana.id] },
      "1" => { description: "", amount: "", participant_ids: [ana.id] }
    }

    assert_equal 1, STORE.load[:tabs].first.purchases.first.items.size
  end

  URL_NFCE = "https://nfce.sefaz.se.gov.br/portal/consultarNFCe.jsp?p=2800|2|1|1|ABC".freeze

  # Troca NfceReader.fetch pela fixture durante o bloco (sem rede nos testes)
  def com_sefaz_falsa(html = File.binread(File.join(__dir__, "fixtures", "nfce_se.html")))
    original = NfceReader.method(:fetch)
    pedidos = []
    NfceReader.define_singleton_method(:fetch) { |url, **| pedidos << url; html }
    yield pedidos
  ensure
    NfceReader.define_singleton_method(:fetch, original)
  end

  def test_ler_nota_preenche_o_form_com_os_itens
    ana, bia = criar_pessoas("Ana", "Bia")
    tab = criar_tab("Casa", [ana, bia])

    com_sefaz_falsa do |pedidos|
      post "/tabs/#{tab.id}/nfce", url: URL_NFCE
      assert_equal [URL_NFCE], pedidos
    end

    assert last_response.ok?, last_response.body
    corpo = last_response.body
    assert_includes corpo, "COMERCIAL RIO CLARO LTDA"
    assert_includes corpo, "LEITE NATIVILLE DESNATADO 1L"
    assert_includes corpo, 'value="R$ 18,99"'
    assert_includes corpo, 'value="2026-11-26"'
    assert_includes corpo, "Nota lida"
    assert_empty STORE.load[:tabs].first.purchases, "ler a nota não lança a compra sozinho"
  end

  def test_ler_nota_de_outro_site_da_erro_sem_buscar
    ana, = criar_pessoas("Ana")
    tab = criar_tab("Casa", [ana])

    com_sefaz_falsa do |pedidos|
      post "/tabs/#{tab.id}/nfce", url: "https://exemplo.com/nota"
      assert_empty pedidos
    end
    assert_equal 422, last_response.status
  end

  def test_nota_ilegivel_da_erro
    ana, = criar_pessoas("Ana")
    tab = criar_tab("Casa", [ana])

    com_sefaz_falsa("<html>fora do ar</html>") { post "/tabs/#{tab.id}/nfce", url: URL_NFCE }
    assert_equal 422, last_response.status
    assert_includes last_response.body, "lance na mão"
  end

  def test_pagina_inicial_abre_vazia
    get "/"
    assert last_response.ok?
    assert_includes last_response.body, "Nenhuma conta aberta"
  end

  def test_cadastra_pessoa_e_rejeita_nome_repetido
    criar_pessoas("Ana")
    post "/people", name: "ana"

    assert_equal 422, last_response.status
    assert_equal %w[Ana], STORE.load[:people].map(&:name)
  end

  def test_cria_tab_e_redireciona_para_ela
    ana, bia = criar_pessoas("Ana", "Bia")
    post "/tabs", name: "Casa", member_ids: [ana.id, bia.id]

    tab = STORE.load[:tabs].first
    assert_equal "/tabs/#{tab.id}", URI(last_response.location).path
    assert_equal [ana, bia], tab.members
  end

  def test_tab_sem_membros_da_erro
    criar_pessoas("Ana")
    post "/tabs", name: "Casa"
    assert_equal 422, last_response.status
  end

  def test_nota_itemizada_gera_transferencias_certas
    ana, bia, caio = criar_pessoas("Ana", "Bia", "Caio")
    tab = criar_tab("Casa", [ana, bia, caio])

    post "/tabs/#{tab.id}/purchases", payer_id: ana.id, date: "2026-11-28", store: "Mercado", items: {
      "0" => { description: "Cerveja", amount: "6", participant_ids: [ana.id] },
      "1" => { description: "Café", amount: "14,00", participant_ids: [ana.id, bia.id] },
      "2" => { description: "Sabão em Pó", amount: "R$ 25,00", participant_ids: [ana.id, bia.id, caio.id] },
      "3" => { description: "Placa de ovos", amount: "17.0", participant_ids: [bia.id, caio.id] }
    }
    assert last_response.redirect?, last_response.body

    salvo = STORE.load[:tabs].first
    assert_equal Money.new(6200), salvo.total
    assert_equal({ ana => Money.new(4066), bia => Money.new(-2383), caio => Money.new(-1683) }, salvo.balances)

    get "/tabs/#{tab.id}"
    assert_includes last_response.body, "R$ 23,83"
    assert_includes last_response.body, "R$ 16,83"
  end

  def test_valor_invalido_mostra_mensagem_e_nao_grava
    ana, = criar_pessoas("Ana")
    tab = criar_tab("Casa", [ana])

    post "/tabs/#{tab.id}/purchases", payer_id: ana.id, items: { "0" => { amount: "abc", participant_ids: [ana.id] } }

    assert_equal 422, last_response.status
    assert_includes last_response.body, "Valor inválido"
    assert_empty STORE.load[:tabs].first.purchases
  end

  def test_item_sem_participante_da_erro
    ana, = criar_pessoas("Ana")
    tab = criar_tab("Casa", [ana])

    post "/tabs/#{tab.id}/purchases", payer_id: ana.id, items: { "0" => { description: "Pão", amount: "5" } }
    assert_equal 422, last_response.status
  end

  def test_apaga_compra
    ana, bia = criar_pessoas("Ana", "Bia")
    tab = criar_tab("Casa", [ana, bia])
    post "/tabs/#{tab.id}/purchases", payer_id: ana.id, items: { "0" => { amount: "10", participant_ids: [ana.id, bia.id] } }
    compra = STORE.load[:tabs].first.purchases.first

    post "/tabs/#{tab.id}/purchases/#{compra.id}/delete"
    assert_empty STORE.load[:tabs].first.purchases
  end

  def test_fechar_tira_da_inicial_e_bloqueia_compras
    ana, = criar_pessoas("Ana")
    tab = criar_tab("Churrasco", [ana])

    post "/tabs/#{tab.id}/close"
    get "/"
    refute_includes last_response.body, "Churrasco"

    get "/tabs"
    assert_includes last_response.body, "Churrasco"

    post "/tabs/#{tab.id}/purchases", payer_id: ana.id, items: { "0" => { amount: "10", participant_ids: [ana.id] } }
    assert_equal 422, last_response.status
  end

  def test_duas_tabs_abertas_nao_se_misturam
    ana, bia = criar_pessoas("Ana", "Bia")
    casa = criar_tab("Casa", [ana, bia])
    role = criar_tab("Rolê", [ana, bia])
    post "/tabs/#{casa.id}/purchases", payer_id: ana.id, items: { "0" => { amount: "10", participant_ids: [ana.id, bia.id] } }

    tabs = STORE.load[:tabs]
    assert_equal 1, tabs.find { |t| t.id == casa.id }.purchases.size
    assert_empty tabs.find { |t| t.id == role.id }.purchases
  end

  def test_duplicar_preenche_nome_e_membros
    ana, bia, caio = criar_pessoas("Ana", "Bia", "Caio")
    tab = criar_tab("Casa", [ana, bia])

    get "/tabs/new?dup=#{tab.id}"
    assert last_response.ok?
    assert_includes last_response.body, 'value="Casa"'
    assert_match(/value="#{bia.id}"\s+checked/, last_response.body)
    refute_match(/value="#{caio.id}"\s+checked/, last_response.body)
  end

  def test_tela_de_nova_conta
    criar_pessoas("Ana")
    get "/tabs/new"
    assert last_response.ok?
    assert_includes last_response.body, "Nova conta"
    assert_includes last_response.body, "Ana"
  end

  def test_tela_de_nova_compra
    ana, = criar_pessoas("Ana")
    tab = criar_tab("Casa", [ana])

    get "/tabs/#{tab.id}/purchases/new"
    assert last_response.ok?
    assert_includes last_response.body, "Nova compra"
    assert_includes last_response.body, %(action="/tabs/#{tab.id}/purchases")
  end

  def test_conta_fechada_nao_abre_nova_compra
    ana, = criar_pessoas("Ana")
    tab = criar_tab("Casa", [ana])
    post "/tabs/#{tab.id}/close"

    get "/tabs/#{tab.id}/purchases/new"
    assert last_response.redirect?
  end

  def test_pagina_da_conta_mostra_contexto_e_link_para_nova_compra
    ana, = criar_pessoas("Ana")
    tab = criar_tab("Casa", [ana])

    get "/tabs/#{tab.id}"
    assert_includes last_response.body, %(href="/tabs/#{tab.id}/purchases/new")
    refute_includes last_response.body, %(action="/tabs/#{tab.id}/purchases"), "o form de compra não fica mais na conta"
  end

  def test_tab_inexistente_da_404
    get "/tabs/nao-existe"
    assert_equal 404, last_response.status
  end
end
