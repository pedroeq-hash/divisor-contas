require "cgi"
require "date"
require "net/http"
require "uri"
require "money"

# Lê a página pública da NFC-e (Sefaz-SE) que o QR code da nota aponta.
# A página segue o layout nacional do DANFE NFC-e: cada item é um <tr id="Item + N">.
class NfceReader
  class Erro < StandardError; end

  HOSTS = %w[nfce.sefaz.se.gov.br www.nfce.se.gov.br nfce.se.gov.br].freeze
  ACENTOS = { "acute" => "\u0301", "grave" => "\u0300", "circ" => "\u0302",
              "tilde" => "\u0303", "uml" => "\u0308", "cedil" => "\u0327" }.freeze

  def self.url_permitida?(url)
    uri = URI.parse(url.to_s.strip.gsub("|", "%7C"))
    %w[http https].include?(uri.scheme) && HOSTS.include?(uri.host&.downcase)
  rescue URI::InvalidURIError
    false
  end

  # O QR aponta para http://www.nfce.se.gov.br, que redireciona para o mesmo host em
  # HTTPS com certificado autoassinado e só então para nfce.sefaz.se.gov.br.
  # Vai direto ao último, que tem certificado válido.
  def self.endereco_direto(url)
    uri = URI.parse(url.to_s.strip.gsub("|", "%7C"))
    "https://nfce.sefaz.se.gov.br#{uri.path}#{"?#{uri.query}" if uri.query}"
  end

  # Busca a página; segue até 3 redirecionamentos, sempre dentro dos HOSTS
  def self.fetch(url, redirecionamentos: 3)
    raise Erro, "Este link não é de uma NFC-e de Sergipe." unless url_permitida?(url)

    uri = URI.parse(endereco_direto(url))
    resposta = Net::HTTP.start(uri.host, uri.port, use_ssl: uri.scheme == "https",
                               open_timeout: 10, read_timeout: 15) do |http|
      http.get(uri.request_uri, "User-Agent" => "Mozilla/5.0 (divisor-contas)")
    end

    case resposta
    when Net::HTTPSuccess then resposta.body
    when Net::HTTPRedirection
      raise Erro, "A Sefaz redirecionou demais." if redirecionamentos.zero?

      fetch(URI.join(uri, resposta["location"]).to_s, redirecionamentos: redirecionamentos - 1)
    else
      raise Erro, "A Sefaz respondeu #{resposta.code}."
    end
  rescue Net::OpenTimeout, Net::ReadTimeout, SocketError, SystemCallError, OpenSSL::SSL::SSLError => e
    raise Erro, "Não consegui falar com a Sefaz (#{e.class.name.split('::').last})."
  end

  def self.parse(html)
    texto = decodificar(html)
    itens = texto.scan(%r{<tr id="Item \+ \d+">(.*?)</tr>}m).map { |(linha)| item_de(linha) }
    if itens.empty?
      # Nota recém-emitida ou QR inválido: a Sefaz responde uma página só com o aviso
      aviso = texto[%r{<div class="avisoErro">(.*?)</div>}m, 1]&.strip
      raise Erro, aviso ? "A Sefaz diz: #{aviso}" : "Não achei itens nesta página."
    end

    {
      store: texto[/class="txtTopo">([^<]*)</, 1]&.strip,
      date: data_de(texto),
      items: itens,
      total: (valor = texto[%r{Valor a pagar R\$:\s*</label>\s*<span[^>]*>([^<]*)<}, 1]) && dinheiro(valor)
    }
  end

  def self.item_de(linha)
    descricao = linha[%r{<span class="txtTit">(.*?)</span>}m, 1].to_s.gsub(/\s+/, " ").strip
    quantidade = linha[%r{Qtde\.:</strong>\s*([^<]*)<}, 1].to_s.strip
    unidade = linha[%r{UN:\s*</strong>\s*([^<]*)<}, 1].to_s.strip
    valor = linha[/<span class="valor">([^<]*)</, 1] or raise Erro, "Item sem valor: #{descricao}"

    descricao += " (#{quantidade} #{unidade})" unless quantidade.empty? || quantidade == "1"
    { description: descricao, amount: dinheiro(valor) }
  end

  def self.data_de(texto)
    dia, mes, ano = texto.match(%r{Data de Emiss[aã]o:\s*</strong>\s*(\d{2})/(\d{2})/(\d{4})})&.captures
    dia ? Date.new(ano.to_i, mes.to_i, dia.to_i) : nil
  end

  # "1.234,56" → Money(123456)
  def self.dinheiro(texto)
    limpo = texto.strip.delete(".")
    limpo += ",00" unless limpo.include?(",")
    Money.parse(limpo)
  rescue ArgumentError
    raise Erro, "Valor que não entendi: #{texto}"
  end

  def self.decodificar(html)
    texto = html.dup.force_encoding("ISO-8859-15").encode("UTF-8")
    texto = texto.gsub(/&([A-Za-z])(acute|grave|circ|tilde|uml|cedil);/) { "#{$1}#{ACENTOS[$2]}".unicode_normalize(:nfc) }
    CGI.unescapeHTML(texto.gsub("&nbsp;", " "))
  end

  private_class_method :item_de, :data_de, :dinheiro, :decodificar
end
