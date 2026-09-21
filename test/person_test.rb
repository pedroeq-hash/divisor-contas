require "test_helper"
require "person"

class PersonTest < Minitest::Test
  def test_cria_e_le_id_e_name
    p = Person.new(id:"p1", name:"Pedro")
    assert_equal "p1", p.id
    assert_equal "Pedro", p.name
  end
  def test_iguais_quado_o_id_bate_mesmo_com_nomes_diferentes
    assert_equal Person.new(id:"p1", name: "José"), Person.new(name:"Pedro", id:"p1")
  end
  def test_diferentes_quando_o_id_defere_mesmo_com_nomes_iguais
    refute_equal Person.new(id:"p1", name:"Pedro"), Person.new(id:"p2", name:"Pedro")
  end
  def test_to_s_e_o_nome
    assert_equal "Pedro", Person.new(id:"p1", name: "Pedro").to_s
  end
  def test_serve_de_chave_de_hash
    a = Person.new(id: "p1", name: "Pedro")
    b = Person.new(id: "p1", name: "Pedro (apelido)")
    tabela = { a => "saldo"}
    assert_equal "saldo", tabela[b]
  end
end