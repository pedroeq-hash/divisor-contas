require "test_helper"
require "nfce_reader"

class NfceReaderTest < Minitest::Test
  def html = File.binread(File.join(__dir__, "fixtures", "nfce_se.html"))

  def nota = @nota ||= NfceReader.parse(html)

  def test_le_loja_e_data
    assert_equal "COMERCIAL RIO CLARO LTDA", nota[:store]
    assert_equal Date.new(2026, 11, 26), nota[:date]
  end

  def test_le_itens_com_valor_total_da_linha
    assert_equal [
      ["LAVA ROUPAS CONCENTRADO TIXAN YPE 1,6KG", Money.new(1899)],
      ["SABONETE LIQUIDO PREMISSE 2,5 LT TANGERINA E CHA VERDE", Money.new(3500)],
      ["LEITE NATIVILLE DESNATADO 1L", Money.new(649)]
    ], nota[:items].map { |i| [i[:description], i[:amount]] }
  end

  def test_le_valor_a_pagar
    assert_equal Money.new(6048), nota[:total]
  end

  def test_quantidade_diferente_de_um_entra_na_descricao
    linha = html.sub("<strong>Qtde.:</strong>1</span><span class=\"RUN\"><strong>UN: </strong>UN",
                     "<strong>Qtde.:</strong>0,535</span><span class=\"RUN\"><strong>UN: </strong>KG")
    assert_equal "LAVA ROUPAS CONCENTRADO TIXAN YPE 1,6KG (0,535 KG)", NfceReader.parse(linha)[:items].first[:description]
  end

  def test_decodifica_acentos
    com_acento = html.sub("LEITE NATIVILLE", "P&Atilde;O DE A&Ccedil;&Uacute;CAR")
    assert_equal "PÃO DE AÇÚCAR DESNATADO 1L", NfceReader.parse(com_acento)[:items].last[:description]
  end

  def test_html_sem_itens_levanta
    erro = assert_raises(NfceReader::Erro) { NfceReader.parse("<html><body>Nota não encontrada</body></html>") }
    assert_equal "Não achei itens nesta página.", erro.message
  end

  def test_pagina_de_aviso_mostra_o_aviso_da_sefaz
    html = %(<BODY oncontextmenu="return false;">\n<div class="avisoErro">QR Code INV&Aacute;LIDO!</div>\n</BODY>)
    erro = assert_raises(NfceReader::Erro) { NfceReader.parse(html) }
    assert_equal "A Sefaz diz: QR Code INVÁLIDO!", erro.message
  end

  def test_aceita_so_urls_da_sefaz_se
    assert NfceReader.url_permitida?("https://nfce.sefaz.se.gov.br/portal/consultarNFCe.jsp?p=123|2|1|1|ABC")
    assert NfceReader.url_permitida?("http://www.nfce.se.gov.br/portal/consultarNFCe.jsp?p=123")
    refute NfceReader.url_permitida?("https://exemplo.com/portal/consultarNFCe.jsp?p=123")
    refute NfceReader.url_permitida?("https://nfce.sefaz.se.gov.br.exemplo.com/x")
    refute NfceReader.url_permitida?("file:///c:/windows/win.ini")
    refute NfceReader.url_permitida?("lixo")
  end

  # www.nfce.se.gov.br passou a servir HTTPS com certificado autoassinado antes de
  # redirecionar. Vai direto ao host final, que tem certificado válido.
  def test_endereco_direto_vai_para_o_host_com_certificado_valido
    assert_equal "https://nfce.sefaz.se.gov.br/portal/consultarNFCe.jsp?p=28%7C2%7C1",
                 NfceReader.endereco_direto("http://www.nfce.se.gov.br/portal/consultarNFCe.jsp?p=28|2|1")
    assert_equal "https://nfce.sefaz.se.gov.br/portal/consultarNFCe.jsp?p=1",
                 NfceReader.endereco_direto("http://nfce.se.gov.br/portal/consultarNFCe.jsp?p=1")
    assert_equal "https://nfce.sefaz.se.gov.br/portal/consultarNFCe.jsp?p=1",
                 NfceReader.endereco_direto(" http://nfce.sefaz.se.gov.br/portal/consultarNFCe.jsp?p=1 ")
  end
end
