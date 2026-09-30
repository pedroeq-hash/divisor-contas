require "person"
require "money"

class Transfer
  attr_reader :from, :to, :amount

  def initialize(from:, to:, amount:)
    @from = from
    @to = to
    @amount = amount
  end

  def to_s = "#{from} → #{to}: #{amount}"
end