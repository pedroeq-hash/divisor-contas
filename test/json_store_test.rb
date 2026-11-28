require "test_helper"
require "json_store"
require "tmpdir"

class JsonStoreTest < Minitest::Test
  def setup
    @dir = Dir.mktmpdir
    @store = JsonStore.new(File.join(@dir, "data", "state.json"))
    @ana = Person.new(id: "p1", name: "ana")
    @bia = Person.new(id: "p2", name: "bia")
    @caio = Person.new(id: "p3", name: "caio")
  end

  def teardown
    FileUtils.rm_rf(@dir)
  end

  def nota_itemizada
    itens = [
      Item.new(description: "Cerveja", amount: Money.new(600), participants: [@ana]),
      Item.new(description: "Café", amount: Money.new(1400), participants: [@ana, @bia]),
      Item.new(description: "Sabão em Pó", amount: Money.new(2500), participants: [@ana, @bia, @caio]),
      Item.new(description: "Placa de ovos", amount: Money.new(1700), participants: [@bia, @caio])
    ]
    Purchase.new(id: "c1", payer: @ana, date: Date.new(2026, 11, 28), items: itens, store: "Mercado")
  end

  def test_arquivo_inexistente_devolve_estado_vazio
    assert_equal({ people: [], tabs: [] }, @store.load)
  end

  def test_round_trip_de_pessoas
    @store.save(people: [@ana, @bia], tabs: [])

    estado = @store.load
    assert_equal [@ana, @bia], estado[:people]
    assert_equal %w[ana bia], estado[:people].map(&:name)
  end

  def test_varias_tabs_abertas_e_fechadas
    casa = Tab.new(id: "t1", name: "Casa", members: [@ana, @bia, @caio])
    role = Tab.new(id: "t2", name: "Rolê de sexta", members: [@ana, @bia])
    role.close!(at: Time.new(2026, 11, 28, 23, 0, 0))
    @store.save(people: [@ana, @bia, @caio], tabs: [casa, role])

    casa2, role2 = @store.load[:tabs]
    assert_equal ["Casa", [@ana, @bia, @caio], :open], [casa2.name, casa2.members, casa2.status]
    assert_equal ["Rolê de sexta", [@ana, @bia], :closed], [role2.name, role2.members, role2.status]
    assert_equal Time.new(2026, 11, 28, 23, 0, 0), role2.closed_at
  end

  def test_nota_itemizada_sobrevive_ao_round_trip
    casa = Tab.new(id: "t1", name: "Casa", members: [@ana, @bia, @caio])
    casa.add_purchase(nota_itemizada)
    @store.save(people: [@ana, @bia, @caio], tabs: [casa])

    casa2 = @store.load[:tabs].first
    compra = casa2.purchases.first
    assert_equal ["c1", @ana, Date.new(2026, 11, 28), "Mercado"], [compra.id, compra.payer, compra.date, compra.store]
    assert_equal %w[Cerveja Café Sabão\ em\ Pó Placa\ de\ ovos], compra.items.map(&:description)
    assert_equal casa.balances, casa2.balances
  end

  def test_save_guarda_backup_do_anterior
    @store.save(people: [@ana], tabs: [])
    @store.save(people: [@ana, @bia], tabs: [])

    backup = JsonStore.new("#{@store.path}.bak").load
    assert_equal [@ana], backup[:people]
  end
end
