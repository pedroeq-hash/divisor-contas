$LOAD_PATH.unshift File.expand_path("../lib", __dir__)
$LOAD_PATH.unshift __dir__

require "minitest/autorun"    # carrega o Minitest e agenda a execução dos testes ao fim do arquivo
