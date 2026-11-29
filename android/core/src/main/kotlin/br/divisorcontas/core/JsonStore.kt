package br.divisorcontas.core

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

class Estado(
    val people: MutableList<Person> = mutableListOf(),
    val tabs: MutableList<Tab> = mutableListOf(),
)

// Repository: o domínio não conhece JSON; só este arquivo sabe ler e gravar.
class JsonStore(val file: File) {
    fun load(): Estado = if (file.exists()) EstadoJson.decode(file.readText(Charsets.UTF_8)) else Estado()

    // Grava num .tmp e troca de nome, para não deixar o arquivo pela metade; guarda o anterior em .bak
    fun save(estado: Estado) {
        file.absoluteFile.parentFile.mkdirs()
        if (file.exists()) file.copyTo(File("${file.path}.bak"), overwrite = true)
        val temporario = File("${file.path}.tmp")
        temporario.writeText(EstadoJson.encode(estado), Charsets.UTF_8)
        Files.move(temporario.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }
}

// Mesmo formato do data/state.json do app Ruby (JsonStore#save)
object EstadoJson {
    @OptIn(ExperimentalSerializationApi::class)
    private val json = Json {
        prettyPrint = true
        prettyPrintIndent = "  "
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    // Igual ao Time#iso8601 do Ruby: 2026-11-28T23:00:00-03:00
    private val HORA = DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ssxxx")

    fun encode(estado: Estado): String = json.encodeToString(EstadoDto.serializer(), EstadoDto(
        people = estado.people.map { PessoaDto(it.id, it.name) },
        tabs = estado.tabs.map { tab ->
            TabDto(
                id = tab.id,
                name = tab.name,
                memberIds = tab.members.map { it.id },
                status = tab.status.name.lowercase(),
                createdAt = tab.createdAt?.format(HORA),
                closedAt = tab.closedAt?.format(HORA),
                purchases = tab.purchases.map { compra ->
                    CompraDto(
                        id = compra.id,
                        payerId = compra.payer.id,
                        date = compra.date.toString(),
                        store = compra.store,
                        items = compra.items.map { ItemDto(it.description, it.amount.cents, it.participants.map { p -> p.id }) },
                    )
                },
            )
        },
    ))

    // Qualquer problema no arquivo vira IllegalArgumentException, com uma mensagem legível
    fun decode(texto: String): Estado {
        val dto = try {
            json.decodeFromString(EstadoDto.serializer(), texto)
        } catch (e: SerializationException) {
            throw IllegalArgumentException("O arquivo não é um backup do Divisor de Contas.", e)
        }
        try {
            val people = dto.people.map { Person(it.id, it.name) }
            val porId = people.associateBy { it.id }
            fun pessoa(id: String) = porId[id] ?: throw IllegalArgumentException("Pessoa $id não está no cadastro.")

            val tabs = dto.tabs.map { t ->
                Tab(
                    id = t.id,
                    name = t.name,
                    members = t.memberIds.map(::pessoa),
                    status = TabStatus.valueOf(t.status.uppercase()),
                    createdAt = t.createdAt?.let(OffsetDateTime::parse),
                    closedAt = t.closedAt?.let(OffsetDateTime::parse),
                    purchases = t.purchases.map { c ->
                        Purchase(
                            id = c.id,
                            payer = pessoa(c.payerId),
                            date = LocalDate.parse(c.date),
                            store = c.store,
                            items = c.items.map { i -> Item(i.description, Money(i.cents), i.participantIds.map(::pessoa)) },
                        )
                    },
                )
            }
            return Estado(people.toMutableList(), tabs.toMutableList())
        } catch (e: DateTimeParseException) {
            throw IllegalArgumentException("Data inválida no arquivo: ${e.parsedString}", e)
        }
    }
}

@Serializable
private class EstadoDto(val version: Int = 1, val people: List<PessoaDto> = emptyList(), val tabs: List<TabDto> = emptyList())

@Serializable
private class PessoaDto(val id: String, val name: String)

@Serializable
private class TabDto(
    val id: String,
    val name: String,
    @SerialName("member_ids") val memberIds: List<String>,
    val status: String,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("closed_at") val closedAt: String? = null,
    val purchases: List<CompraDto> = emptyList(),
)

@Serializable
private class CompraDto(
    val id: String,
    @SerialName("payer_id") val payerId: String,
    val date: String,
    val store: String? = null,
    val items: List<ItemDto>,
)

@Serializable
private class ItemDto(
    val description: String,
    val cents: Long,
    @SerialName("participant_ids") val participantIds: List<String>,
)
