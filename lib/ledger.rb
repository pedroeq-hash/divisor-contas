require "purchase"

class Ledger
  attr_reader :purchases

  def initialize(purchases)
    @purchases = purchases
  end

  # Retorna um array sem dup com todas as pessoas envolvidas na conta
  def people = (purchases.map(&:payer) + purchases.flat_map(&:participants)).uniq
  
  # Retorna um dic com o saldo de cada pessoa
  def balances
    credito = purchases.reduce({}) { |acum, compra| acum.merge({ compra.payer => compra.total }) { |_, credito_acum, credito_compra| credito_acum + credito_compra}}
    debito = purchases.reduce({}) { |acum, compra| acum.merge(compra.shares.transform_values{ |valor| -valor}) { |_, debito_acum, debito_compra | debito_acum + debito_compra}}

    credito.merge(debito) {|_, valor_credito, valor_debito| valor_credito + valor_debito}
  end
end