require "money"
require "person"

class Item
  attr_reader :description, :amount, :participants

  def initialize(description:, amount:, participants:)
    raise ArgumentError, "amount precisa ser Money positivo" unless amount.is_a?(Money) && amount.positive?
    raise ArgumentError, "participants não pode estar vazio" unless participants.is_a?(Array) && !participants.empty?

    @description = description
    @amount = amount
    @participants = participants
  end

  def shares = participants.zip(amount.split(participants.size)).to_h
end