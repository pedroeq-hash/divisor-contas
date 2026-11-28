require "test_helper"
require "tab"
require "date"

class TabTest < Minitest::Test
  def setup
    @ana = Person.new(id: "p1", name: "ana")
    @bia = Person.new(id: "p2", name: "bia")
    @caio = Person.new(id: "p3", name: "caio")
    @tab = Tab.new(id: "t1", name: "Casa", members: [@ana, @bia, @caio])
  end

  def compra(id: "c1", payer: @ana, valor: 3000, participants: [@ana, @bia, @caio])
    item = Item.new(description: "Mercado", amount: Money.new(valor), participants: participants)
    Purchase.new(id: id, payer: payer, date: Date.new(2026, 11, 28), items: [item])
  end

  def test_inicializacao
    assert_equal "Casa", @tab.name
    assert_equal [@ana, @bia, @caio], @tab.members
  end

  def test_tab_recem_criada_status_open
    assert_equal :open, @tab.status
    assert @tab.open?
    refute @tab.closed?
  end

  def test_members_vazio_levanta
    assert_raises(ArgumentError) { Tab.new(id: "t2", name: "Vazia", members: []) }
  end

  def test_add_purchase_acumula
    @tab.add_purchase(compra(id: "c1"))
    @tab.add_purchase(compra(id: "c2"))

    assert_equal %w[c1 c2], @tab.purchases.map(&:id)
    assert_equal Money.new(6000), @tab.total
  end

  def test_add_purchase_de_quem_nao_e_membro_levanta
    dani = Person.new(id: "p4", name: "dani")

    assert_raises(ArgumentError) { @tab.add_purchase(compra(payer: dani)) }
    assert_raises(ArgumentError) { @tab.add_purchase(compra(participants: [@ana, dani])) }
  end

  def test_balances_inclui_membro_sem_movimento
    @tab.add_purchase(compra(valor: 1000, participants: [@ana, @bia]))

    assert_equal({ @ana => Money.new(500), @bia => Money.new(-500), @caio => Money.zero }, @tab.balances)
  end

  def test_tab_vazia_tem_saldos_zerados_e_nenhuma_transferencia
    assert(@tab.balances.values.all?(&:zero?))
    assert_empty @tab.transfers
  end

  def test_settlement_reflete_as_compras
    @tab.add_purchase(compra(valor: 3000))

    assert_equal [
      Transfer.new(from: @bia, to: @ana, amount: Money.new(1000)),
      Transfer.new(from: @caio, to: @ana, amount: Money.new(1000))
    ].to_set, @tab.transfers.to_set
  end

  def test_remove_purchase
    @tab.add_purchase(compra(id: "c1"))
    @tab.add_purchase(compra(id: "c2"))
    @tab.remove_purchase("c1")

    assert_equal %w[c2], @tab.purchases.map(&:id)
  end

  def test_replace_purchase_troca_mantendo_a_posicao
    @tab.add_purchase(compra(id: "c1", valor: 1000))
    @tab.add_purchase(compra(id: "c2", valor: 2000))
    @tab.replace_purchase(compra(id: "c1", valor: 9000))

    assert_equal %w[c1 c2], @tab.purchases.map(&:id)
    assert_equal Money.new(11000), @tab.total
  end

  def test_replace_purchase_com_id_desconhecido_levanta
    @tab.add_purchase(compra(id: "c1"))
    assert_raises(ArgumentError) { @tab.replace_purchase(compra(id: "c9")) }
  end

  def test_replace_purchase_valida_membros
    dani = Person.new(id: "p4", name: "dani")
    @tab.add_purchase(compra(id: "c1"))

    assert_raises(ArgumentError) { @tab.replace_purchase(compra(id: "c1", payer: dani)) }
  end

  def test_replace_purchase_apos_close_levanta
    @tab.add_purchase(compra(id: "c1"))
    @tab.close!
    assert_raises(ArgumentError) { @tab.replace_purchase(compra(id: "c1", valor: 500)) }
  end

  def test_close_muda_status_e_grava_closed_at
    momento = Time.new(2026, 11, 28, 20, 0, 0)
    @tab.close!(at: momento)

    assert @tab.closed?
    assert_equal momento, @tab.closed_at
  end

  def test_add_purchase_apos_close_levanta
    @tab.close!
    assert_raises(ArgumentError) { @tab.add_purchase(compra) }
  end

  def test_close_duas_vezes_levanta
    @tab.close!
    assert_raises(ArgumentError) { @tab.close! }
  end
end
