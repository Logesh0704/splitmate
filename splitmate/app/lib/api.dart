import 'dart:convert';
import 'package:http/http.dart' as http;

/// Like a Spring service class: all server calls live here.
/// URLs are relative to the page; dev-proxy.js forwards them to the emulator and backend.
/// Development only: with a real Firebase project we switch to the firebase_auth package.
class Api {
  String? _token;

  Future<void> authenticate(String email, String password, {required bool isNew}) async {
    final action = isNew ? 'signUp' : 'signInWithPassword';
    final res = await http.post(
      Uri.base.resolve('/identitytoolkit.googleapis.com/v1/accounts:$action?key=fake'),
      headers: {'Content-Type': 'application/json'},
      body: jsonEncode({'email': email, 'password': password, 'returnSecureToken': true}),
    );
    final body = jsonDecode(res.body);
    if (res.statusCode != 200) throw Exception(body['error']['message']);
    _token = body['idToken'];
  }

  Future<List<dynamic>> groups() async {
    final res = await http.get(Uri.base.resolve('/api/v1/groups'),
        headers: {'Authorization': 'Bearer $_token'});
    if (res.statusCode != 200) throw Exception('Server returned ${res.statusCode}');
    return jsonDecode(res.body);
  }

  void signOut() => _token = null;
}
