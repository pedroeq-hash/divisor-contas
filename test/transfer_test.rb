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
end