require "test_helper"
require "purchase"
require "date"

class PurchaseTest < Minitest::Test
  def test_cria_valido
    a = Person.new(id: "p1", name: "A")
    item = Item.new(description: "Arroz", amount: Money.new(1000), participants:[a])
    compra = Purchase.new(id: "c1", payer: a, date: Date.new(2026, 9, 18), items: [item])

    assert_equal a, compra.payer
    assert_equal Date.new(2026, 9, 18), compra.date
    assert_equal [item], compra.items
  end
  def test_items_vazio_levanta
    a = Person.new(id: "p1", name: "A")
    assert_raises(ArgumentError) { Purchase.new(id: "c1", payer: a, date: Date.today, items: [])}
  end
  def test_total_soma_os_itens
    a = Person.new(id: "p1", name: "A")
    b = Person.new(id: "p2", name: "B")
    item1 = Item.new(description: "Arroz", amount: Money.new(1000), participants: [a, b])
    item2 = Item.new(description: "Feijão", amount: Money.new(500), participants: [a, b])
    compra = Purchase.new(id: "c1", payer: a, date: Date.today, items: [item1, item2])

    assert_equal Money.new(1500), compra.total
  end
  def test_shares_mescla_itens_da_mesma_pessoa
    a = Person.new(id: "p1", name: "A")
    b = Person.new(id: "p2", name: "B")
    item1 = Item.new(description: "Arroz", amount: Money.new(1000), participants: [a, b])
    item2 = Item.new(description: "Cerveja do A", amount: Money.new(300), participants: [a])
    compra = Purchase.new(id: "c1", payer: a, date: Date.today, items: [item1, item2])

    assert_equal({ a => Money.new(800), b => Money.new(500) }, compra.shares)
  end
  def test_shares_valores_somam_o_total
    a = Person.new(id: "p1", name: "A")
    b = Person.new(id: "p2", name: "B")
    item1 = Item.new(description: "Arroz", amount: Money.new(1000), participants: [a, b])
    item2 = Item.new(description: "Feijão", amount: Money.new(700), participants: [a, b])
    compra = Purchase.new(id: "c1", payer: a, date: Date.today, items: [item1, item2])

    soma_shares = compra.shares.values.reduce(Money.zero, :+)
    assert_equal compra.total, soma_shares
  end
  def test_participants_sem_duplicatas
    a = Person.new(id: "p1", name: "A")
    b = Person.new(id: "p2", name: "B")
    item1 = Item.new(description: "Arroz", amount: Money.new(1000), participants: [a, b])
    item2 = Item.new(description: "Cerveja do A", amount: Money.new(300), participants: [a])
    compra = Purchase.new(id: "c1", payer: a, date: Date.today, items: [item1, item2])

    assert_equal [a, b], compra.participants
  end
end