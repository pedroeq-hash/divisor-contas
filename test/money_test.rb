require "test_helper"
require "money"

class MoneyTest < Minitest::Test
  def test_guarda_o_valor_em_centavos
    assert_equal 500, Money.new(500).cents
  end
  def test_iguais_quando_os_centavos_batem
    assert_equal Money.new(100), Money.new(100)
  end
  def test_diferentes_quando_os_centavos_diferem
    refute_equal Money.new(100), Money.new(101)
  end
  def test_e_imutavel
    assert Money.new(100).frozen?
  end
  def test_zero_nao_tem_centavos
    assert_equal Money.new(0), Money.zero
  end
  def test_soma_dois_valores
    assert_equal Money.new(300), Money.new(100) + Money.new(200)
  end
  def test_subtrai_dois_valores
    assert_equal Money.new(300) - Money.new(100), Money.new(200)
  end
  def test_negativo_de_um_valor
    assert_equal (-Money.new(100)),  Money.new(-100)
  end
  def test_multiplica_cents_por_numero
    assert_equal Money.new(100) * 3, Money.new(300)
  end
  def test_compara_valores
    assert Money.new(100) < Money.new(200)
    assert Money.new(200) > Money.new(100)
  end
  def test_ordena_uma_lista
    ordenada = [Money.new(300), Money.new(100), Money.new(200)].sort
    assert_equal [Money.new(100), Money.new(200), Money.new(300)], ordenada
  end
  def test_comparable_money_com_outro_tipo
    assert_raises(ArgumentError) { Money.new(200) > 1 }
  end
  def test_sinal
    assert Money.new(1).positive?
    assert Money.new(-1).negative?
    assert Money.zero.zero?
  end
  def test_parse
    assert_equal Money.new(1234), Money.parse("12,34")
    assert_equal Money.new(1234), Money.parse("12.34")
    assert_equal Money.new(1200), Money.parse("12")
    assert_equal Money.new(5), Money.parse("0,05")
    assert_raises(ArgumentError) { Money.parse("12,345") }
    assert_raises(ArgumentError) { Money.parse("abc") }
    assert_raises(ArgumentError) { Money.parse("") }
  end
  def test_eql_e_hash
    a = Money.new(100)
    b = Money.new(100)

    assert a.eql?(b)
    assert_equal a.hash, b.hash
    
    tabela = { a => "encontrado"}
    assert_equal "encontrado", tabela[b] # prova real: b acha o valor guardado com a chave a
  end
  def test_to_s
    assert_equal "R$ 12,34", Money.new(1234).to_s
    assert_equal "R$ 0,05", Money.new(5).to_s
    assert_equal "R$ 100,00", Money.new(10000).to_s
  end
  def test_split_divisao_exata
    assert_equal [Money.new(100)] * 3, Money.new(300).split(3)
  end
  def test_split_com_resto
    assert_equal [Money.new(334), Money.new(333), Money.new(333)], Money.new(1000).split(3)
  end
  def test_split_soma_sempre_bate
    partes = Money.new(1001).split(7)
    assert_equal Money.new(1001), partes.reduce(Money.zero, :+)
  end
  def test_split_tamanho_certo
    assert_equal 4, Money.new(100).split(4).size
  end
  def test_split_por_um
    assert_equal [Money.new(100)], Money.new(100).split(1)
  end
end