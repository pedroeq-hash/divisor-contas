require "test_helper"
require "settlement"

class SettlementTest < Minitest::Test
  def test_transfers_vazio
    balances = { 
      a = Person.new(id: "p1", name: "Pedro") => Money.zero,
      b = Person.new(id: "p2", name: "João") => Money.zero,
      c = Person.new(id: "p3", name: "Carlos") => Money.zero
    }
    settl = Settlement.new(balances)

    assert_equal [], settl.transfers
  end
  def test_todo_amount_positivo_e_transferencias_zeram_saldo
    balances = {
      a = Person.new(id: "p1", name: "Pedro") => Money.new(70),
      b = Person.new(id: "p2", name: "João") => Money.new(30),
      c = Person.new(id: "p3", name: "Carla") => Money.new(-60),
      d = Person.new(id: "p4", name: "José") => Money.new(-40)
    }
    settl = Settlement.new(balances)

    rec = balances.dup
    settl.transfers.each do |transfer|
      rec[transfer.from] += transfer.amount
      rec[transfer.to] -= transfer.amount
    end

    assert settl.transfers.all? { |t| t.amount.positive? }
    assert_equal ({a => Money.new(70), b => Money.new(30), c => Money.new(-60), d => Money.new(-40)}), settl.balances
    assert rec.values.all? { |t| t.zero?}
  end
  def test_size_menor_pessoas_com_saldo_menos_um
    balances = {
      a = Person.new(id: "p1", name: "Pedro") => Money.new(70),
      b = Person.new(id: "p2", name: "João") => Money.new(30),
      c = Person.new(id: "p3", name: "Carla") => Money.new(-60),
      d = Person.new(id: "p4", name: "José") => Money.new(-40)
    }
    settl = Settlement.new(balances)

    assert settl.transfers.size <= 3
  end
  def test_pombo_correio
    balances = {
      a = Person.new(id: "p1", name: "Pedro") => Money.new(50),
      b = Person.new(id: "p2", name: "João") => Money.new(0),
      c = Person.new(id: "p3", name: "Carla") => Money.new(-50)
    }
    settl = Settlement.new(balances)

    assert settl.transfers.size == 1
    assert_equal [Transfer.new(from: c, to: a, amount: Money.new(50))], settl.transfers
  end
  def test_valor_de_cada_transfer
    balances = {
      a = Person.new(id: "p1", name: "Pedro") => Money.new(70),
      b = Person.new(id: "p2", name: "João") => Money.new(30),
      c = Person.new(id: "p3", name: "Carla") => Money.new(-60),
      d = Person.new(id: "p4", name: "José") => Money.new(-40)
    }
    settl = Settlement.new(balances)

    transfers_arr = [
      Transfer.new(from: c, to: a, amount: Money.new(60)),
      Transfer.new(from: d, to: b, amount: Money.new(30)),
      Transfer.new(from: d, to: a, amount: Money.new(10))
    ]

    assert_equal transfers_arr, settl.transfers
  end
  def test_soma_diferente_de_zero_gera_erro_com_saldo_inicial_zero
    balances = {
      a = Person.new(id: "p1", name: "Pedro") => Money.new(50),
      b = Person.new(id: "p2", name: "João") => Money.new(0)
    }
    
    assert_raises(ArgumentError) do Settlement.new(balances) end
  end
  def test_soma_diferente_de_zero_gera_erro_sem_saldo_inicial_zero
    balances = {
      a = Person.new(id: "p1", name: "Pedro") => Money.new(80),
      b = Person.new(id: "p2", name: "João") => Money.new(-30)
    }

    assert_raises(ArgumentError) do Settlement.new(balances) end
  end
  def test_balances_vazio
    assert_equal [], Settlement.new({}).transfers
  end
end