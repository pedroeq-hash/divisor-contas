class Money
  def initialize(cents) # construtor
    @cents = cents
    freeze # congela o objeto atual após definir os atributos
  end
  
  # Definição de método de igualdade
  def ==(other)
    # 1. Verifica se é da classe Money e se tem o mesmo valor
    other.is_a?(Money) && cents == other.cents
  end
  
  attr_reader :cents
end