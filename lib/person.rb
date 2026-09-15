class Person
  attr_reader :id, :name

  def initialize(id:, name:)
    @id = id
    @name = name
  end

  # Define método de igualdade
  def ==(other) = other.is_a?(Person) && other.id == id
  # Define método eql?' como alias para '=='
  alias eql? ==
  # Define método hash
  def hash = id.hash
  
  # Define
  def to_s = name
end