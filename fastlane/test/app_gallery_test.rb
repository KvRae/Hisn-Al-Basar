require "minitest/autorun"
require "socket"
require "tempfile"
require_relative "../lib/app_gallery"
require_relative "../lib/store_listing"

# Talks to a stand-in on this computer that answers as Huawei's documentation says.
class AppGalleryTest < Minitest::Test
  OK = { ret: { code: 0, msg: "success" } }.freeze

  def setup
    @server = TCPServer.new("127.0.0.1", 0)
    @base = "http://127.0.0.1:#{@server.addr[1]}"
    @requests = []
    @answers = {
      "/api/oauth2/v1/token" => { access_token: "token-1" },
      "/api/publish/v2/appid-list" => OK.merge(appids: [{ key: "Hisn", value: "42" }]),
      "/api/publish/v2/upload-url/for-obs" => OK.merge(
        urlInfo: { objectId: "object-1", url: "#{@base}/file", headers: { "Authorization" => "signed", "Content-Type" => "application/octet-stream" } }
      ),
      "/file" => {},
      "/api/publish/v2/app-file-info" => OK,
      "/api/publish/v2/app-info" => OK,
      "/api/publish/v2/app-language-info" => OK,
      "/api/publish/v2/app-submit" => OK
    }
    @thread = Thread.new { loop { serve(@server.accept) } }
    @apk = Tempfile.new(["store", ".apk"], binmode: true).tap { _1.write("\x00\xFFapk\r\n".b * 1000); _1.flush }
    @log = []
  end

  def teardown
    @thread.kill
    @server.close
    @apk.close!
  end

  def serve(socket)
    method, target = socket.gets.split
    headers = {}
    while (line = socket.gets.chomp) != ""
      key, value = line.split(": ", 2)
      headers[key.downcase] = value
    end
    path, query = target.split("?")
    body = socket.read(headers["content-length"].to_i)
    @requests << { method: method, path: path, query: URI.decode_www_form(query.to_s).to_h, headers: headers, body: body }
    answer = @answers[path]
    answer = answer.shift if answer.is_a?(Array)
    text = answer.is_a?(Integer) ? "" : answer.to_json
    socket.write("HTTP/1.1 #{answer.is_a?(Integer) ? answer : 200} X\r\nContent-Length: #{text.bytesize}\r\nConnection: close\r\n\r\n#{text}")
    socket.close
  end

  def upload(**options)
    AppGallery.new(client_id: "id", client_secret: "very-secret", base: @base, log: @log.method(:<<), wait: ->(_) {})
              .upload(@apk.path, package: "com.kvrae.hisn", **options)
  end

  def paths = @requests.map { _1[:path].split("/").last }

  def test_uploads_a_draft_and_submits_nothing
    upload
    assert_equal %w[token appid-list for-obs file app-file-info], paths
    place, file, info = @requests.last(3)
    assert_equal({ "appId" => "42", "fileName" => File.basename(@apk.path), "contentLength" => "7000",
                   "sha256" => Digest::SHA256.file(@apk.path).hexdigest, "chineseMainlandFlag" => "0" }, place[:query])
    assert_equal ["id", "Bearer token-1"], place[:headers].values_at("client_id", "authorization")
    assert_equal ["PUT", File.binread(@apk.path)], file.values_at(:method, :body)
    assert_equal ["signed", "application/octet-stream", nil], file[:headers].values_at("authorization", "content-type", "client_id")
    assert_equal({ "fileType" => 5, "files" => [{ "fileName" => File.basename(@apk.path), "fileDestUrl" => "object-1" }] },
                 JSON.parse(info[:body]))
    refute_match(/very-secret|token-1/, @log.join)
  end

  def test_submits_when_asked_and_waits_for_the_package
    @answers["/api/publish/v2/app-submit"] = [{ ret: { code: 204_144_727, msg: "being compiled" } }, OK]
    upload(submit: true)
    assert_equal %w[app-submit app-submit], paths.last(2)
  end

  def test_sends_the_store_page_before_the_package
    page = StoreListing::Page.new(lang: "ar", texts: { appName: "حصن" }, icon: @apk.path, screenshots: [@apk.path] * 3)
    upload(listing: Struct.new(:pages, :privacy_policy).new([page], "https://example.org/privacy"))
    sent = @requests.select { _1[:method] == "PUT" && _1[:path] != "/file" }.map { JSON.parse(_1[:body]) }
    assert_equal({ "privacyPolicy" => "https://example.org/privacy" }, sent[0])
    assert_equal({ "lang" => "ar", "appName" => "حصن" }, sent[1])
    assert_equal [["ar", 0, nil, 1], ["ar", 2, 0, 3], [nil, 5, nil, 1]],
                 (sent.drop(2).map { [*_1.values_at("lang", "fileType", "imgShowType"), _1["files"].size] })
  end

  def test_a_refused_login_stops_everything
    @answers["/api/oauth2/v1/token"] = { ret: '{"code":1,"msg":"bad client"}' }
    error = assert_raises(AppGallery::Error) { upload }
    assert_match(/bad client/, error.message)
    refute_match(/very-secret/, error.message)
    assert_equal %w[token], paths
  end

  def test_failures_are_failures
    { "appid-list" => OK.merge(appids: []), "upload-url/for-obs" => { ret: { code: 204_144_645, msg: "no" } },
      "app-file-info" => 500, "app-submit" => { ret: { code: 204_144_664, msg: "incomplete" } } }.each do |path, answer|
      setup
      @answers["/api/publish/v2/#{path}"] = answer
      assert_raises(AppGallery::Error, path) { upload(submit: true) }
    end
    setup
    @answers["/file"] = 403
    assert_raises(AppGallery::Error) { upload }
    refute_includes paths, "app-file-info"
  end

  def test_needs_both_secrets
    assert_raises(AppGallery::Error) { AppGallery.new(client_id: "id", client_secret: "") }
  end
end
