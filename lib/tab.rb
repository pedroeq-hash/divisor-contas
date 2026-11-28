require "ledger"
require "settlement"

class Tab
  attr_reader :id, :name, :members, :status, :purchases, :created_at, :closed_at

  def initialize(id:, name:, members:, status: :open, purchases: [], created_at: Time.now, closed_at: nil)
    raise ArgumentError, "a conta precisa de pelo menos um membro" if members.nil? || members.empty?

    @id = id
    @name = name
    @members = members
    @status = status
    @purchases = purchases.dup
    @created_at = created_at
    @closed_at = closed_at
  end

  def open? = status == :open
  def closed? = status == :closed

  def add_purchase(purchase)
    validar_compra(purchase)
    @purchases << purchase
  end

  def replace_purchase(purchase)
    validar_compra(purchase)
    posicao = @purchases.index { |compra| compra.id == purchase.id }
    raise ArgumentError, "compra não encontrada" if posicao.nil?

    @purchases[posicao] = purchase
  end

  def remove_purchase(purchase_id)
    raise ArgumentError, "conta fechada não pode ser alterada" if closed?

    @purchases.reject! { |compra| compra.id == purchase_id }
  end

  def total = purchases.sum(Money.zero, &:total)

  # Saldo de todos os membros, inclusive quem não tem movimento (Money.zero)
  def balances
    zerados = members.to_h { |membro| [membro, Money.zero] }
    zerados.merge(Ledger.new(purchases).balances)
  end

  def settlement = Settlement.new(balances)
  def transfers = settlement.transfers

  def close!(at: Time.now)
    raise ArgumentError, "conta já está fechada" if closed?

    @status = :closed
    @closed_at = at
  end

  private

  def validar_compra(purchase)
    raise ArgumentError, "conta fechada não aceita compras" if closed?
    raise ArgumentError, "quem pagou não é membro da conta" unless members.include?(purchase.payer)

    fora = purchase.participants - members
    raise ArgumentError, "não são membros da conta: #{fora.join(", ")}" unless fora.empty?
  end
end
