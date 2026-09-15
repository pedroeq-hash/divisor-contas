class Money
  include Comparable
  attr_reader :cents
  
  def initialize(cents) # construtor
    @cents = cents
    freeze # congela o objeto atual após definir os atributos
  end
  
  # Define método de igualdade
  def ==(other) = other.is_a?(Money) && cents == other.cents  # 1. Verifica se é da classe Money e se tem o mesmo valor
  # Define método eql? como alias 
  alias eql? == # deve sempre vir após a definição do método '=='
  def hash = cents.hash # somente o cents define o hash
    # Define 0 cents
  def self.zero = new(0) #endless method Ruby 3+
  # Define método de soma
  def +(other) = Money.new(cents + other.cents)
  # Define método de subtração
  def -(other) = Money.new(cents - other.cents)
  # Define método de centavos negativo
  def -@ = Money.new(-cents)
  # Define método de multiplicação de cents por número
  def *(other) = Money.new(cents * other)
  # Define método spaceship
  def <=>(other)
    return nil unless other.is_a?(Money) # Retorna nil se other não for Money
    cents <=> other.cents
  end
  # Define método aritmético para validar se cents é maior que 0
  def positive? = cents > 0
  # Define método aritmético para validar se cents é igual a 0
  def zero? = cents == 0
  # Define método aritmético para validar se cents é menor que 0
  def negative? = cents < 0

  # Define método parse
  def self.parse(valor_string)
    raise ArgumentError unless (valor_string.is_a?(String) && valor_string.match?(/\A([0-9]+\.[0-9]{2}|[0-9]+,[0-9]{2}|[0-9]+)\z/))
  
    parte_inteira, parte_decimal = valor_string.split(/[.,]/)
    valor = parte_inteira.to_i * 100 + parte_decimal.to_i
    new(valor)
  end
  # Define método to_s
  def to_s
    reais, centavos = cents.divmod(100)
    "R$ #{reais},#{centavos.to_s.rjust(2,"0")}"
  end
  # Define o método split 
  def split(n)
    parcela, resto = cents.divmod(n)
    Array.new(n) { |idx| idx < resto ? Money.new(parcela + 1) : Money.new(parcela)}
  end
end