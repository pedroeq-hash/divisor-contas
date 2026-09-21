require "item"

class Purchase
  attr_reader :id, :payer, :date, :items, :store

  def initialize(id:, payer:, date:, items:, store: nil)
    raise ArgumentError unless !items.empty?
    # Por que só precisamos verificar se item não é vazio? Acabou a necessidade de validação dos outros parâmetros?
    @id = id
    @payer = payer
    @date = date
    @items = items
    @store = store
  end

  # Retorna o valor total da conta
  def total = items.sum(Money.zero) { |item| item.amount }

  # Calcula quanto cada participante gastou na conta
  def shares = items.reduce({}) { |acum, item| acum.merge(item.shares) { |_, money_acum, money_item| money_acum + money_item}}

  # Retorna um Array com os participantes sem duplicatas
  def participants = items.flat_map(&:participants).uniq
end