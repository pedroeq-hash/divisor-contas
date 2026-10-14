require "person"
require "money"

class Transfer
  attr_reader :from, :to, :amount
  
  def initialize(from:, to:, amount:)
    @from = from
    @to = to
    @amount = amount
    freeze
  end
  
  def ==(other)
    other.is_a?(self.class) &&
      (
        (from == other.from) &&
        (to == other.to) &&
        (amount == other.amount)
      )
  end

  def hash = [from, to, amount].hash

  alias_method :eql?, :==


  def to_s = "#{from} → #{to}: #{amount}"
end