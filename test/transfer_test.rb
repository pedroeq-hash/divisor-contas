require "test_helper"
require "transfer"

class TransferTest < Minitest::Test 
  def test_cria_e_le_from_to_amount
    a = Person.new(id: "p1", name: "Pedro")
    b = Person.new(id: "p2", name: "João")
    transf = Transfer.new(from: a, to: b, amount: Money.new(1000))

    assert_equal a, transf.from
    assert_equal b, transf.to
    assert_equal Money.new(1000), transf.amount
  end
  def test_to_s
    a = Person.new(id: "p1", name: "Pedro")
    b = Person.new(id: "p2", name: "João")
    transf = Transfer.new(from: a, to: b, amount: Money.new(1000))

    assert_equal "Pedro → João: R$ 10,00", transf.to_s
  end
  def test_iguais_quando_from_to_amount_batem
    a = Person.new(id: "p1", name: "Pedro")
    b = Person.new(id: "p2", name: "João")
    transf1 = Transfer.new(from: a, to: b, amount: Money.new(450))
    transf2 = Transfer.new(from: a, to: b, amount: Money.new(450))

    assert_equal transf1, transf2
  end
  def test_diferentes_quando_um_dos_campos_diferem_amount
    a = Person.new(id: "p1", name: "Pedro")
    b = Person.new(id: "p2", name: "João")
    transf1 = Transfer.new(from: a, to: b, amount: Money.new(450))
    transf2 = Transfer.new(from: a, to: b, amount: Money.new(350))

    refute_equal transf1, transf2
  end
  def test_diferentes_quando_um_dos_campos_diferem_from
    a = Person.new(id: "p1", name: "Pedro")
    b = Person.new(id: "p2", name: "João")
    c = Person.new(id: "p3", name: "José")
    transf1 = Transfer.new(from: a, to: b, amount: Money.new(450))
    transf2 = Transfer.new(from: c, to: b, amount: Money.new(450))

    refute_equal transf1, transf2
  end
  def test_diferentes_quando_um_dos_campos_diferem_to
    a = Person.new(id: "p1", name: "Pedro")
    b = Person.new(id: "p2", name: "João")
    c = Person.new(id: "p3", name: "José")
    transf1 = Transfer.new(from: a, to: c, amount: Money.new(450))
    transf2 = Transfer.new(from: a, to: b, amount: Money.new(450))

    refute_equal transf1, transf2
  end
  def test_dois_transfer_iguais_viram_uma_chave_so_no_hash
    a = Person.new(id: "p1", name: "Pedro")
    b = Person.new(id: "p2", name: "João")
    transf1 = Transfer.new(from: a, to: b, amount: Money.new(450))
    transf2 = Transfer.new(from: a, to: b, amount: Money.new(450))

    assert transf1.eql?(transf2)
    assert_equal transf1.hash, transf2.hash
    assert_equal 1, { transf1 => 1 }[transf2]
  end
  def test_frozen
    a = Person.new(id: "p1", name: "Pedro")
    b = Person.new(id: "p2", name: "João")
    transf = Transfer.new(from: a, to: b, amount: Money.new(450))

    assert transf.frozen?
  end
end