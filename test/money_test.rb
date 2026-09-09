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
    assert Money.new(100).frozen?()
  end
  def test_zero_nao_tem_centavos
    assert_equal Money.new(0), Money.zero
  end
end