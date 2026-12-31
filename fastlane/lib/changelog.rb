# What is new in each version, in Arabic and English. The public release shows the entry of its version.
class Changelog
  TODO = "TODO".freeze

  def initialize(path)
    @path = path
    @text = File.read(path, encoding: "UTF-8")
  end

  # Notes are separated by semicolons. Missing ones become a TODO, which is never published.
  def self.lines(notes)
    lines = notes.to_s.split(/[;؛\n]/).map(&:strip).reject(&:empty?)
    lines.empty? ? [TODO] : lines
  end

  # Puts a new entry above the older ones.
  def add(version, arabic: nil, english: nil, date: Time.now.strftime("%Y-%m-%d"))
    raise "The changelog already has #{version.name}" if entry(version.name)

    new = <<~ENTRY
      ## #{version.name} (#{version.code}) - #{date}

      ### العربية

      #{list(arabic)}

      ### English

      #{list(english)}

    ENTRY
    first = @text.index(/^## /) || @text.length
    @text = @text.dup.insert(first, new)
    File.write(@path, @text)
  end

  # The text under the heading of a version, or nil.
  def entry(name)
    @text[/^## #{Regexp.escape(name)} [^\n]*\n(.*?)(?=^## |\z)/m, 1]&.strip
  end

  # The entry, but only if it is fit to be published.
  def notes(name)
    text = entry(name) or raise "The changelog has no entry for #{name}"
    raise "The changelog entry for #{name} still says #{TODO}" if text.include?(TODO)
    raise "The changelog entry for #{name} is empty" unless text.match?(/^- \S/)

    text
  end

  private

  def list(notes) = Changelog.lines(notes).map { |line| "- #{line}" }.join("\n")
end
