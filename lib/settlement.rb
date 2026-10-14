require "transfer"

class Settlement
  attr_reader :balances

  def initialize(balances)
    raise ArgumentError, "Soma de saldos diferente de zero" unless balances.values.sum(Money.zero) == Money.zero
    @balances = balances
  end

  def transfers
    @transfers ||= begin
      copia_balances = balances.dup
      transfer_lista = []

      while copia_balances.values.any? { |v| !v.zero? }
        pessoa_maior_credor = copia_balances.max_by{ |chave, valor| valor}.first
        pessoa_maior_devedor = copia_balances.min_by{ |chave, valor| valor}.first
        menor_valor_transferir = Money.new([copia_balances[pessoa_maior_credor].cents, copia_balances[pessoa_maior_devedor].cents.abs].min)

        transfer_lista << Transfer.new(
          from: pessoa_maior_devedor,
          to: pessoa_maior_credor,
          amount: menor_valor_transferir
        )

        copia_balances[pessoa_maior_credor] -= menor_valor_transferir
        copia_balances[pessoa_maior_devedor] += menor_valor_transferir
      end

      transfer_lista
    end
  end
end