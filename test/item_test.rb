require "test_helper"
require "item"
require "money"
require "person"

class ItemTest < Minitest::Test
  def test_cria_valido
    a = Person.new(id: "p1", name: "A")
    b = Person.new(id: "p2", name: "B")
    item = Item.new(description: "Arroz", amount: Money.new(1000), participants: [a, b])
  
    assert_equal "Arroz", item.description
    assert_equal Money.new(1000), item.amount
    assert_equal [a, b], item.participants
  end
  def test_amount_zero_ou_negativo_levanta
    a = Person.new(id: "p1", name: "A")
    assert_raises(ArgumentError) { Item.new(description: "X", amount: Money.zero, participants:[a])}
    assert_raises(ArgumentError) { Item.new(description: "X", amount: -Money.new(100), participants:[a])}
  end
  def test_participants_vazio_levanta
    assert_raises(ArgumentError) { Item.new(description: "X", amount: Money.new(100), participants: [])}
  end
  def test_shares_divisao_exata
    a = Person.new(id: "p1", name: "A")
    b = Person.new(id: "p2", name: "B")
    item = Item.new(description: "X", amount: Money.new(200), participants: [a, b])
    assert_equal({ a => Money.new(100), b => Money.new(100) }, item.shares)
  end
  def test_shares_com_resto
    a = Person.new(id: "p1", name: "A")
    b = Person.new(id: "p2", name: "B")
    c = Person.new(id: "p3", name: "C")
    item = Item.new(description: "X", amount: Money.new(1000), participants:[a, b, c])
    assert_equal({ a => Money.new(334), b => Money.new(333), c => Money.new(333) }, item.shares)
  end
  def test_shares_para_uma_pessoa
    a = Person.new(id: "p1", name: "A")
    item = Item.new(description: "Cerveja do A", amount: Money.new(1500), participants: [a])
    assert_equal({ a => Money.new(1500) }, item.shares)
  end
end