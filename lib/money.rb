class Money
  include Comparable
  attr_reader :cents
  
  def initialize(cents) # construtor
    @cents = cents
    freeze # congela o objeto atual após definir os atributos
  end
  
  # Define método de igualdade
  def ==(other)
    # 1. Verifica se é da classe Money e se tem o mesmo valor
    other.is_a?(Money) && cents == other.cents
  end
  # Define 0 cents
  def self.zero = new(0) #endless method Ruby 3+
  # Define método de soma
  def +(other)
    Money.new(cents + other.cents)
  end
  # Define método de subtração
  def -(other)
    Money.new(cents - other.cents)
  end
  # Define método de centavos negativo
  def -@
    Money.new(-cents)
  end
  # Define método de multiplicação de cents por número
  def *(other)
    Money.new(cents * other)
  end
  # Define método spaceship
  def <=>(other)
    return nil if !other.is_a?(Money) # Retorna nil se other não for Money
    cents <=> other.cents
  end
  # Define método aritmético para validar se cents é maior que 0
  def positive?
    cents > 0
  end
  # Define método aritmético para validar se cents é igual a 0
  def zero?
    cents == 0
  end
  # Define método aritmético para validar se cents é menor que 0
  def negative?
    cents < 0
  end
end