require "test_helper"
require "ledger"
require "date"

class LedgerTest < Minitest::Test
  def test_cria_ledger_vazio
    purchases = []
    l1 = Ledger.new(purchases)

    assert_equal Hash.new, l1.balances # Qual outra maneira para se representar um dic vazio?
  end
  def test_uma_compra_um_item_dois_participantes
    a = Person.new(id: "p1", name: "Pedro")
    b = Person.new(id: "p2", name: "João")
    item = Item.new(description: "Arroz", amount: Money.new(1000), participants: [a, b])
    compra = Purchase.new(id: "c1", payer: a, date: Date.today, items: [item])
    l1 = Ledger.new([compra])

    assert_equal ({a=> Money.new(500), b => Money.new(-500)}), l1.balances
  end
  def test_tres_compras_sete_itens_varios_participantes
    a = Person.new(id: "p1", name: "Pedro")
    b = Person.new(id: "p2", name: "João")
    c = Person.new(id: "p3", name: "José")
    d = Person.new(id: "p4", name: "Victor")
    e = Person.new(id: "p5", name: "Mateus")
    item1 = Item.new(description: "Arroz", amount: Money.new(1000), participants: [c, a])
    item2 = Item.new(description: "Feijão", amount: Money.new(800), participants: [b, d])
    item3 = Item.new(description: "Carne", amount: Money.new(3500), participants: [a, b, e])
    item4 = Item.new(description: "Leite", amount: Money.new(1200), participants: [c, d, e])
    item5 = Item.new(description: "Pão", amount: Money.new(600), participants: [a, d])
    item6 = Item.new(description: "Café", amount: Money.new(1500), participants: [b, c, e])
    item7 = Item.new(description: "Queijo", amount: Money.new(2200), participants: [a, b, c, d])
    compra1 = Purchase.new(id: "c1", payer: c, date: Date.today, items: [item3, item2, item1])
    compra2 = Purchase.new(id: "c2", payer: d, date: Date.today, items: [item6])
    compra3 = Purchase.new(id: "c3", payer: a, date: Date.today, items: [item5, item4, item7])
    ledge = Ledger.new([compra1, compra2, compra3])

    assert_equal Money.zero, ledge.balances.values.reduce(Money.zero, :+)
  end
  def test_duas_compras_dois_itens_tres_participantes
    a = Person.new(id: "p1", name: "Pedro")
    b = Person.new(id: "p2", name: "João")
    c = Person.new(id: "p3", name: "José")
    item1 = Item.new(description: "Cerveja", amount: Money.new(1000), participants: [a])
    item2 = Item.new(description: "Pizza", amount: Money.new(8000), participants: [b, c])
    compra1 = Purchase.new(id: "c1", payer: a, date: Date.today, items: [item1])
    compra2 = Purchase.new(id: "c2", payer: a, date: Date.today, items: [item2])
    ledge = Ledger.new([compra1, compra2])

    assert_equal Money.zero, ledge.balances.values.reduce(Money.zero, :+)
  end
  def test_pombo_correio
    a = Person.new(id: "p1", name: "Pedro")
    b = Person.new(id: "p2", name: "João")
    c = Person.new(id: "p3", name: "José")
    item1 = Item.new(description: "Apoio de pé", amount: Money.new(10000), participants: [a, b])
    item2 = Item.new(description: "Mochila", amount: Money.new(10000), participants: [b, c])
    compra1 = Purchase.new(id: "c1", payer: a, date: Date.today, items: [item1])
    compra2 = Purchase.new(id: "c2", payer: b, date: Date.today, items: [item2])
    ledge = Ledger.new([compra1, compra2])

    assert_equal ({a => Money.new(5000), b => Money.zero, c => Money.new(-5000)}) ,ledge.balances 
  end
  def test_nota_de_mercado_itemizada
    a = Person.new(id: "p1", name: "Pedro")
    b = Person.new(id: "p2", name: "João")
    c = Person.new(id: "p3", name: "José")
    item1 = Item.new(description: "Cerveja", amount: Money.new(600), participants: [a])
    item2 = Item.new(description: "Café", amount: Money.new(1400), participants: [a, b])
    item3 = Item.new(description: "Sabão em Pó", amount: Money.new(2500), participants: [a, b, c])
    item4 = Item.new(description: "Placa de ovos", amount: Money.new(1700), participants: [b, c])
    compra = Purchase.new(id: "c1", payer: a, date: Date.today, items: [item1, item2, item3, item4])
    ledge = Ledger.new([compra])

    assert_equal ({a => Money.new(4066), b => Money.new(-2383), c => Money.new(-1683)}), ledge.balances
    assert_equal Money.zero, ledge.balances.values.reduce(Money.zero, :+)
  end
  def test_people
    a = Person.new(id: "p1", name: "Pedro")
    b = Person.new(id: "p2", name: "João")
    c = Person.new(id: "p3", name: "José")
    item1 = Item.new(description: "Cerveja", amount: Money.new(600), participants: [a])
    item2 = Item.new(description: "Café", amount: Money.new(1400), participants: [a, b])
    item3 = Item.new(description: "Sabão em Pó", amount: Money.new(2500), participants: [a, b, c])
    item4 = Item.new(description: "Placa de ovos", amount: Money.new(1700), participants: [b, c])
    compra = Purchase.new(id: "c1", payer: a, date: Date.today, items: [item1, item2, item3, item4])
    ledge = Ledger.new([compra])

    assert_equal [a, b, c], ledge.people
  end
end