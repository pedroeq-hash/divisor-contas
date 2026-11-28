require "json"
require "date"
require "time"
require "fileutils"
require "tab"

# Repository: o domínio não conhece JSON; só esta classe sabe ler e gravar o arquivo.
class JsonStore
  attr_reader :path

  def initialize(path)
    @path = path
  end

  def load
    return { people: [], tabs: [] } unless File.exist?(path)

    dados = JSON.parse(File.read(path, encoding: "UTF-8"))
    people = dados.fetch("people", []).map { |p| Person.new(id: p["id"], name: p["name"]) }
    por_id = people.to_h { |p| [p.id, p] }
    tabs = dados.fetch("tabs", []).map { |t| tab_de(t, por_id) }

    { people: people, tabs: tabs }
  end

  def save(people:, tabs:)
    dados = {
      "version" => 1,
      "people" => people.map { |p| { "id" => p.id, "name" => p.name } },
      "tabs" => tabs.map { |t| hash_da_tab(t) }
    }

    FileUtils.mkdir_p(File.dirname(path))
    FileUtils.cp(path, "#{path}.bak") if File.exist?(path)
    temporario = "#{path}.tmp"
    File.write(temporario, JSON.pretty_generate(dados), encoding: "UTF-8")
    File.rename(temporario, path)
  end

  private

  def hash_da_tab(tab)
    {
      "id" => tab.id,
      "name" => tab.name,
      "member_ids" => tab.members.map(&:id),
      "status" => tab.status.to_s,
      "created_at" => tab.created_at&.iso8601,
      "closed_at" => tab.closed_at&.iso8601,
      "purchases" => tab.purchases.map { |c| hash_da_compra(c) }
    }
  end

  def hash_da_compra(compra)
    {
      "id" => compra.id,
      "payer_id" => compra.payer.id,
      "date" => compra.date.iso8601,
      "store" => compra.store,
      "items" => compra.items.map do |item|
        {
          "description" => item.description,
          "cents" => item.amount.cents,
          "participant_ids" => item.participants.map(&:id)
        }
      end
    }
  end

  def tab_de(t, por_id)
    compras = t.fetch("purchases", []).map { |c| compra_de(c, por_id) }
    Tab.new(
      id: t["id"],
      name: t["name"],
      members: t["member_ids"].map { |id| por_id.fetch(id) },
      status: t["status"].to_sym,
      purchases: compras,
      created_at: t["created_at"] && Time.iso8601(t["created_at"]),
      closed_at: t["closed_at"] && Time.iso8601(t["closed_at"])
    )
  end

  def compra_de(c, por_id)
    itens = c["items"].map do |i|
      Item.new(
        description: i["description"],
        amount: Money.new(i["cents"]),
        participants: i["participant_ids"].map { |id| por_id.fetch(id) }
      )
    end
    Purchase.new(id: c["id"], payer: por_id.fetch(c["payer_id"]), date: Date.iso8601(c["date"]),
                 items: itens, store: c["store"])
  end
end
